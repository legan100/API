package de.legan100.api.utils;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;

public class FileManager {

    private static final File API_FOLDER = new File("plugins/API");
    private static final File BACKEND_FOLDER = new File("plugins/Backend");

    private static final File MYSQL_FILE = new File(API_FOLDER, "mysql.yml");
    private static final File MESSAGE_FILE = new File(API_FOLDER, "message_de_DE.yml");
    private static final File BACKEND_MESSAGE_FILE = new File(BACKEND_FOLDER, "message_de_DE.yml");
    private static final File MAINTENANCE_FILE = new File(API_FOLDER, "wartung.yml");

    public static void createFile() {

        createFolder(API_FOLDER);
        createFolder(BACKEND_FOLDER);
        createMySQLFile();
        createMessageFile();
        createBackendMessageFile();
        createMaintenanceFile();
        System.out.println("System >> Alle Config-Dateien wurden geladen!");
    }

    private static void createFolder(File folder) {
        if (!folder.exists() && !folder.mkdirs()) {
            System.err.println("System >> Ordner konnte nicht erstellt werden: " + folder.getPath());
        }
    }

    private static void createMySQLFile() {
        YamlConfiguration cfg = loadConfig(MYSQL_FILE);
        cfg.addDefault("MySQL.host", "127.0.0.1");
        cfg.addDefault("MySQL.port", 3307);
        cfg.addDefault("MySQL.database", "lobby");
        cfg.addDefault("MySQL.user", "lobbyuser");
        cfg.addDefault("MySQL.password", "starkesPasswort");
        cfg.options().copyDefaults(true);
        saveConfig(cfg, MYSQL_FILE);
    }

    private static void createMessageFile() {
        YamlConfiguration cfg = loadConfig(MESSAGE_FILE);
        cfg.addDefault("message.prefix", "&aSystem &8>> &e");
        cfg.addDefault("message.noPerms", "&cDafür benötigst du einen höheren Rang.");
        cfg.addDefault("message.onlyPlayerAllowed", "Dieser Befehl ist nur für Spieler gedacht.");
        cfg.addDefault("message.offlinePlayer","Spieler ist offline.");
        cfg.addDefault("message.unknownCMD", "&cUnbekannter Command!");
        cfg.addDefault("message.addmoney.usage","/addmoney <Spielername> <Betrag>");
        cfg.addDefault("message.pay.usage", "/pay <name> <betrag>");
        cfg.addDefault("message.pay.notEnoughMoney", "Du hast nicht genug Geld.");
        cfg.addDefault("message.pay.minOne","Du musst mindestens 1 Münze zahlen.");
        cfg.addDefault("message.removemoney.minus", "Du kannst den Spieler nicht ins Minus setzen.");
        cfg.addDefault("message.wartung.enable","&cWartungsmodus aktivieren");
        cfg.addDefault("message.wartung.disable","&aWartungsmodus deaktivieren");
        cfg.addDefault("message.wartung.team", "&cDer Wartungsmodus ist aktiviert.");
        cfg.addDefault("message.wartung.deaktiviert","&aDer Wartungsmodus ist deaktiviert.");
        cfg.addDefault("message.wartung.status.enabled","&cDer Wartungsmodus ist aktiv.");
        cfg.addDefault("message.wartung.status.disabled","&aDer Wartungsmodus ist deaktiviert.");
        cfg.addDefault("message.teleport.worldNotFound","&cDie Welt konnte nicht gefunden werden.");
        cfg.addDefault("message.teleport.spawnNotSet","&cDer Spawn wurde noch nicht eingerichtet.");
        cfg.addDefault("message.error.team", "Es ist ein Fehler aufgetreten. Bitte melde dich beim Devteam.");
        cfg.addDefault("message.error.player", "Es ist ein Fehler aufgetreten. Bitte melde dich beim Serverteam.");
        cfg.addDefault("message.chat.deaktivieren", "Chat wurde deaktiviert");
        cfg.addDefault("message.chat.aktivieren", "Chat wurde aktiviert");
        cfg.addDefault("message.chat.deaktiviert", "Der Chat wurde deaktiviert");
        cfg.addDefault("message.discord.discord", "Unser Discord:");
        cfg.addDefault("message.ts.ts", "Unser TS: legendenarmy.de");
        cfg.addDefault("message.regeln.regeln", "Unser Regelwerk");
        cfg.addDefault("message.rang.vorstand", "Du bist Vorstand");
        cfg.addDefault("message.rang.mod", "Du bist Admin");
        cfg.addDefault("message.rang.media", "Du bist Media");
        cfg.addDefault("message.rang.mitarbeiter", "Du bist Mitarbeiter");
        cfg.addDefault("message.rang.spieler", "Du bist Spieler");
        cfg.options().copyDefaults(true);
        saveConfig(cfg, MESSAGE_FILE);
    }

    private static void createBackendMessageFile() {
        YamlConfiguration cfg = loadConfig(BACKEND_MESSAGE_FILE);
        cfg.addDefault("message.prefix", "&aSystem &8>> &e");
        cfg.addDefault("message.noPerms","&cDafür benötigst du einen höheren Rang.");
        cfg.addDefault("message.onlyPlayerAllowed","Dieser Befehl ist nur für Spieler gedacht.");
        cfg.addDefault("message.offlinePlayer", "Spieler ist offline.");
        cfg.addDefault("message.unknownCMD","&cUnbekannter Command!");
        cfg.options().copyDefaults(true);
        saveConfig(cfg, BACKEND_MESSAGE_FILE);
    }

    private static void createMaintenanceFile() {
        YamlConfiguration cfg = loadConfig(MAINTENANCE_FILE);
        cfg.addDefault("Wartung.Enabled", false);
        cfg.options().copyDefaults(true);
        saveConfig(cfg, MAINTENANCE_FILE);
    }

    public static YamlConfiguration loadConfig(File file) {
        return YamlConfiguration.loadConfiguration(file);
    }

    public static YamlConfiguration getMessageConfig() {
        return loadConfig(MESSAGE_FILE);
    }

    public static YamlConfiguration getMySQLConfig() {
        return loadConfig(MYSQL_FILE);
    }

    public static YamlConfiguration getBackendMessageConfig() {
        return loadConfig(BACKEND_MESSAGE_FILE);
    }

    public static YamlConfiguration getMaintenanceConfig() {
        return loadConfig(MAINTENANCE_FILE);
    }

    public static String getMessage(String path) {
        return getMessage(path, path);
    }

    public static String getMessage(String path, String fallback) {
        String message = getMessageConfig().getString(path, fallback);
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static String getPrefix() {
        return getMessage("message.prefix", "&aSystem &8>> &e");
    }

    public static String getFullMessage(String path) {
        return getPrefix() + getMessage(path);
    }

    public static String getString(File file, String path) {
        return loadConfig(file).getString(path);
    }

    public static int getInt(File file, String path) {
        return loadConfig(file).getInt(path);
    }

    public static boolean getBoolean(File file, String path) {
        return loadConfig(file).getBoolean(path);
    }

    public static void setValue(File file, String path, Object value) {
        YamlConfiguration cfg = loadConfig(file);
        cfg.set(path, value);
        saveConfig(cfg, file);
    }

    public static boolean saveConfig(YamlConfiguration cfg, File file) {
        try {
            createFolder(file.getParentFile());
            cfg.options().copyDefaults(true);
            cfg.save(file);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean reloadMessages() {
        if (!MESSAGE_FILE.exists()) {
            createMessageFile();
        }
        return MESSAGE_FILE.exists();
    }

    public static boolean reloadMySQL() {
        if (!MYSQL_FILE.exists()) {
            createMySQLFile();
        }
        return MYSQL_FILE.exists();
    }

    public static boolean reloadAll() {
        createFile();
        return MESSAGE_FILE.exists() && MYSQL_FILE.exists() && BACKEND_MESSAGE_FILE.exists() && MAINTENANCE_FILE.exists();
    }

    public static File getAPIFile(String name) {
        return new File(API_FOLDER, name);
    }

    public static File getBackendFile(String name) {
        return new File(BACKEND_FOLDER, name);
    }
}