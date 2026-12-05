
package de.legan100.api.utils;

import de.legan100.api.API;
import de.legan100.api.commands.localadmin.CMD_Wartung;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.io.File;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class BackendClient {

    public enum Status {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        RECONNECTING,
        SHUTDOWN
    }

    private static final File CONFIG_FILE = FileManager.getAPIFile("backend.yml");

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "Backend-Executor");
        thread.setDaemon(true);
        return thread;
    });

    private final AtomicBoolean connecting = new AtomicBoolean(false);
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private final AtomicBoolean restartScheduled = new AtomicBoolean(false);

    private final Object socketLock = new Object();
    private final Object sendLock = new Object();

    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile BufferedReader in;
    private volatile Thread listenerThread;
    private volatile Status status = Status.DISCONNECTED;

    private volatile long lastPong;
    private volatile int reconnectAttempts;

    private ScheduledFuture<?> reconnectFuture;
    private ScheduledFuture<?> pingFuture;

    private BukkitTask restartTask;

    private String host;
    private int port;
    private int connectTimeout;
    private int reconnectDelay;
    private int maxReconnectAttempts;
    private int pingInterval;
    private int pingTimeout;

    public BackendClient() {
        loadConfig();
    }

    private void loadConfig() {
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(CONFIG_FILE);

        cfg.addDefault("Backend.host", "127.0.0.1");
        cfg.addDefault("Backend.port", 10000);
        cfg.addDefault("Backend.connectTimeout", 3000);
        cfg.addDefault("Backend.reconnectDelay", 5000);
        cfg.addDefault("Backend.maxReconnectAttempts", 0);
        cfg.addDefault("Backend.pingInterval", 5000);
        cfg.addDefault("Backend.pingTimeout", 15000);

        cfg.options().copyDefaults(true);
        FileManager.saveConfig(cfg, CONFIG_FILE);

        host = cfg.getString("Backend.host", "127.0.0.1");
        port = cfg.getInt("Backend.port", 10000);
        connectTimeout = Math.max(1000, cfg.getInt("Backend.connectTimeout", 3000));
        reconnectDelay = Math.max(1000, cfg.getInt("Backend.reconnectDelay", 5000));
        maxReconnectAttempts = Math.max(0, cfg.getInt("Backend.maxReconnectAttempts", 0));
        pingInterval = Math.max(1000, cfg.getInt("Backend.pingInterval", 5000));
        pingTimeout = Math.max(pingInterval * 2, cfg.getInt("Backend.pingTimeout", 15000));
    }

    public void connect() {
        if (shuttingDown.get()) return;
        executor.execute(this::connectInternal);
    }

    private void connectInternal() {
        if (shuttingDown.get() || isConnected() || !connecting.compareAndSet(false, true)) return;

        status = reconnectAttempts == 0 ? Status.CONNECTING : Status.RECONNECTING;

        Socket newSocket = new Socket();

        try {
            newSocket.connect(new InetSocketAddress(host, port), connectTimeout);
            newSocket.setKeepAlive(true);
            newSocket.setTcpNoDelay(true);
            newSocket.setSoTimeout(1000);

            BufferedReader newIn = new BufferedReader(
                    new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8)
            );

            PrintWriter newOut = new PrintWriter(
                    newSocket.getOutputStream(), true, StandardCharsets.UTF_8
            );

            synchronized (socketLock) {
                if (shuttingDown.get()) {
                    newSocket.close();
                    return;
                }

                socket = newSocket;
                in = newIn;
                out = newOut;
            }

            status = Status.CONNECTED;
            reconnectAttempts = 0;
            lastPong = System.currentTimeMillis();

            cancelReconnect();
            startHeartbeat();

            log("Connected to " + host + ":" + port);
            notifyAdmins("§a[BackendClient] Connected");

            send("statsport_" + API.getInstance().getServer().getPort());

            startListener(newSocket, newIn);

        } catch (Exception e) {
            closeSocket(newSocket);
            status = Status.DISCONNECTED;
            log("Connection failed: " + e.getMessage());
            scheduleReconnect();
        } finally {
            connecting.set(false);
        }
    }

    private void startListener(Socket currentSocket, BufferedReader reader) {
        Thread thread = new Thread(() -> {
            try {
                String line;

                while (!shuttingDown.get() && !currentSocket.isClosed()) {
                    try {
                        line = reader.readLine();
                    } catch (SocketTimeoutException ignored) {
                        continue;
                    }

                    if (line == null) break;

                    handle(line);
                }
            } catch (IOException e) {
                if (!shuttingDown.get()) {}
            } finally {
                handleDisconnect(currentSocket);
            }
        });

        thread.setName("Backend-Listener");
        thread.setDaemon(true);
        listenerThread = thread;
        thread.start();
    }

    private void handle(String msg) {
        if (msg == null || msg.isEmpty()) return;

        log("Received: " + msg);

        if (msg.equalsIgnoreCase("pong")) {
            lastPong = System.currentTimeMillis();
            return;
        }

        if (msg.equalsIgnoreCase("bc_globalrestart_allow")) {
            runSync(this::scheduleRestart);
            return;
        }

        if (msg.startsWith("gbc_")) {
            String message = msg.substring(4);
            runSync(() -> {
                Bukkit.broadcastMessage("§9-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*");
                Bukkit.broadcastMessage("");
                Bukkit.broadcastMessage(message);
                Bukkit.broadcastMessage("");
                Bukkit.broadcastMessage("§9-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*-*");
            });
            return;
        }

        if (msg.equalsIgnoreCase("bc_backendrestart")) {
            notifyAdmins("§c[Backend] Der Backendserver wird neugestartet.");
            return;
        }

        if (msg.equalsIgnoreCase("maintenance_on")) {
            runSync(() -> setMaintenance(true));
            return;
        }

        if (msg.equalsIgnoreCase("maintenance_off")) {
            runSync(() -> setMaintenance(false));
            return;
        }

        if (msg.equalsIgnoreCase("maintenance_status")) {
            send("maintenance_status_" + CMD_Wartung.isWartung());
        }
    }

    private void startHeartbeat() {
        cancelHeartbeat();

        pingFuture = executor.scheduleAtFixedRate(() -> {
            if (!isConnected()) return;

            if (System.currentTimeMillis() - lastPong > pingTimeout) {
                log("Heartbeat timeout");
                disconnectSocket();
                return;
            }

            send("ping");
        }, pingInterval, pingInterval, TimeUnit.MILLISECONDS);
    }

    private void cancelHeartbeat() {
        if (pingFuture != null) {
            pingFuture.cancel(false);
            pingFuture = null;
        }
    }

    private void scheduleReconnect() {
        if (shuttingDown.get() || isConnected()) return;

        synchronized (socketLock) {
            if (reconnectFuture != null && !reconnectFuture.isDone()) return;

            reconnectAttempts++;

            if (maxReconnectAttempts > 0 && reconnectAttempts > maxReconnectAttempts) {
                status = Status.DISCONNECTED;
                log("Maximum reconnect attempts reached");
                notifyAdmins("§c[BackendClient] Backend nicht erreichbar.");
                return;
            }

            status = Status.RECONNECTING;

            log("Reconnect attempt " + reconnectAttempts);

            notifyAdmins("§e[BackendClient] Reconnect attempt " + reconnectAttempts);

            reconnectFuture = executor.schedule(() -> {
                reconnectFuture = null;
                connectInternal();
            }, reconnectDelay, TimeUnit.MILLISECONDS);
        }
    }

    private void cancelReconnect() {
        synchronized (socketLock) {
            if (reconnectFuture != null) {
                reconnectFuture.cancel(false);
                reconnectFuture = null;
            }
        }
    }

    private void handleDisconnect(Socket disconnectedSocket) {
        synchronized (socketLock) {
            if (socket != disconnectedSocket) return;

            socket = null;
            in = null;
            out = null;
        }

        cancelHeartbeat();
        closeSocket(disconnectedSocket);

        if (!shuttingDown.get()) {
            status = Status.DISCONNECTED;
            scheduleReconnect();
        }
    }

    private void disconnectSocket() {
        Socket currentSocket = socket;

        if (currentSocket != null) {
            handleDisconnect(currentSocket);
        } else {
            scheduleReconnect();
        }
    }

    public void send(String msg) {
        if (!isConnected() || msg == null) return;

        synchronized (sendLock) {
            PrintWriter writer = out;

            if (writer == null) return;

            writer.println(msg);

            if (writer.checkError()) {
                disconnectSocket();
            }
        }
    }

    public boolean isConnected() {
        Socket currentSocket = socket;
        return status == Status.CONNECTED
                && currentSocket != null
                && currentSocket.isConnected()
                && !currentSocket.isClosed();
    }

    public Status getStatus() {
        return status;
    }

    public int getReconnectAttempts() {
        return reconnectAttempts;
    }

    public void broadcast(String message) {
        send("gbc_" + message);
    }

    public void requestGlobalRestart() {
        send("bc_globalrestart");
    }

    public void requestMaintenanceStatus() {
        send("maintenance_status");
    }

    public void setMaintenance(boolean enabled) {
        CMD_Wartung.setWartung(enabled);

        if (enabled) {
            Bukkit.broadcastMessage("§cDer Wartungsmodus wurde aktiviert.");

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.hasPermission("system.team") && !player.isWhitelisted()) {
                    player.kickPlayer(
                            "\n\n§cZurzeit befinden wir uns im Wartungsmodus.\n\n" +
                                    "§aTeamSpeak: LegendenArmy.de"
                    );
                }
            }

            send("maintenance_on");
        } else {
            Bukkit.broadcastMessage("§aDer Wartungsmodus wurde deaktiviert.");
            send("maintenance_off");
        }
    }

    private void scheduleRestart() {
        if (!restartScheduled.compareAndSet(false, true)) return;

        int[] countdown = {60, 30, 10, 5, 4, 3, 2, 1};

        for (int seconds : countdown) {
            Bukkit.getScheduler().runTaskLater(API.getInstance(),
                    () -> Bukkit.broadcastMessage("§cNeustart in §e" + seconds + " §cSekunden!"),
                    (60L - seconds) * 20L);
        }

        restartTask = Bukkit.getScheduler().runTaskLater(
                API.getInstance(),
                Bukkit::shutdown,
                60L * 20L
        );
    }

    private void notifyAdmins(String message) {
        if (shuttingDown.get()) return;

        runSync(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.hasPermission("backend.admin")) {
                    player.sendMessage(message);
                }
            }
        });
    }

    private void runSync(Runnable runnable) {
        if (shuttingDown.get() || !Bukkit.isPrimaryThread() && !API.getInstance().isEnabled()) return;

        Bukkit.getScheduler().runTask(API.getInstance(), () -> {
            if (!shuttingDown.get()) runnable.run();
        });
    }

    private void log(String message) {
        Bukkit.getLogger().info("[BackendClient] " + message);
    }

    private void closeSocket(Socket target) {
        if (target == null) return;

        try {
            target.close();
        } catch (IOException ignored) {
        }
    }

    public void disconnect() {
        if (!shuttingDown.compareAndSet(false, true)) return;

        status = Status.SHUTDOWN;

        cancelHeartbeat();
        cancelReconnect();

        if (restartTask != null) {
            restartTask.cancel();
            restartTask = null;
        }

        Socket currentSocket = socket;

        synchronized (socketLock) {
            socket = null;
            in = null;
            out = null;
        }

        closeSocket(currentSocket);

        Thread thread = listenerThread;

        if (thread != null) {
            thread.interrupt();
        }

        executor.shutdownNow();

        log("Disconnected");
    }
}
