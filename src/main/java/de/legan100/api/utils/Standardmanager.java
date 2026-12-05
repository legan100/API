
package de.legan100.api.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Standardmanager {

    private static boolean toggleLocalMaintence = false;

    public static void teleportPlayer(Player p, String w, double x, double y, double z, float yaw, float pitch, String s) {
        if (tryTeleportPlayer(p, w, x, y, z, yaw, pitch)) {
            p.closeInventory();
            sendMessage(p, "Du hast dich zu " + s + " §eteleportiert.");
        }
    }

    public static boolean tryTeleportPlayer(Player p, String w, double x, double y, double z, float yaw, float pitch) {
        World world = Bukkit.getWorld(w);
        if (world == null) {
            sendMessage(p, "§cDie Welt konnte nicht gefunden werden.");
            return false;
        }
        Location location = new Location(world, x, y, z, yaw, pitch);
        return p.teleport(location);
    }

    public static void teleportToSpawn(Player p) {
        File file = new File("plugins/LobbySystem/spawns.yml");
        if (!file.exists()) {
            sendMessage(p, "§cDer Spawn wurde nicht eingerichtet.");
            return;
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        String world = cfg.getString("Spawn.Worldname");
        if (world == null || !cfg.contains("Spawn.X") || !cfg.contains("Spawn.Y") || !cfg.contains("Spawn.Z")) {
            sendMessage(p, "§cDie Spawn-Konfiguration ist ungültig.");
            return;
        }
        teleportPlayer(p, world, cfg.getDouble("Spawn.X"), cfg.getDouble("Spawn.Y"), cfg.getDouble("Spawn.Z"), (float) cfg.getDouble("Spawn.Yaw"), (float) cfg.getDouble("Spawn.Pitch"), "§aSpawn");
    }

    public static boolean setSpawn(Location location) {
        if (location == null || location.getWorld() == null) return false;
        File file = new File("plugins/LobbySystem/spawns.yml");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        cfg.set("Spawn.Worldname", location.getWorld().getName());
        cfg.set("Spawn.X", location.getX());
        cfg.set("Spawn.Y", location.getY());
        cfg.set("Spawn.Z", location.getZ());
        cfg.set("Spawn.Yaw", location.getYaw());
        cfg.set("Spawn.Pitch", location.getPitch());
        return FileManager.saveConfig(cfg, file);
    }

    public static void getItem(Material material, String displayName, Inventory inv, int slot) {
        if (material == null || inv == null || slot < 0 || slot >= inv.getSize()) return;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    public static void getItem(Material material, String displayName, List<String> lore, Inventory inv, int slot) {
        if (material == null || inv == null || slot < 0 || slot >= inv.getSize()) return;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        inv.setItem(slot, item);
    }

    public static void getCloseItem(Inventory inv, int slot) {
        getItem(Material.BARRIER, "§4Schließen", inv, slot);
    }

    public static void clearInventory(Inventory inv) {
        if (inv != null) inv.clear();
    }

    public static void fillInventory(Inventory inv, Material material) {
        if (inv == null || material == null) return;
        ItemStack item = new ItemStack(material);
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, item.clone());
        }
    }

    public static void openInventory(Player p, Inventory inv) {
        if (p != null && inv != null) p.openInventory(inv);
    }

    public static void sendMessage(Player p, String message) {
        if (p != null) p.sendMessage(FileManager.getPrefix() + message);
    }

    public static void sendMessage(Player p, String path, String fallback) {
        sendMessage(p, FileManager.getMessage(path, fallback));
    }

    public static void broadcast(String message) {
        Bukkit.broadcastMessage(FileManager.getPrefix() + message);
    }

    public static void broadcast(String permission, String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission(permission)) sendMessage(player, message);
        }
    }

    public static boolean isOnline(String name) {
        return Bukkit.getPlayerExact(name) != null;
    }

    public static Player getPlayer(String name) {
        return Bukkit.getPlayerExact(name);
    }

    public static void kickPlayer(Player p, String reason) {
        if (p != null && p.isOnline()) p.kickPlayer(FileManager.getPrefix() + reason);
    }

    public static List<String> getOnlinePlayers() {
        List<String> players = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            players.add(player.getName());
        }
        return players;
    }

    public static int getOnlineCount() {
        return Bukkit.getOnlinePlayers().size();
    }

    public static boolean hasPermission(Player p, String permission) {
        return p != null && p.hasPermission(permission);
    }

    public static void healPlayer(Player p) {
        if (p == null) return;
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setSaturation(20);
        p.setFireTicks(0);
    }

    public static void clearPlayer(Player p) {
        if (p == null) return;
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        p.setItemOnCursor(null);
    }

    public static void removePotionEffects(Player p) {
        if (p == null) return;
        for (PotionEffect effect : p.getActivePotionEffects()) {
            p.removePotionEffect(effect.getType());
        }
    }

    public static void setGamemode(Player p, GameMode mode) {
        if (p == null || mode == null) return;
        p.setGameMode(mode);
    }

    public static void setSurvival(Player p) {
        setGamemode(p, GameMode.SURVIVAL);
    }

    public static void setCreative(Player p) {
        setGamemode(p, GameMode.CREATIVE);
    }

    public static void setAdventure(Player p) {
        setGamemode(p, GameMode.ADVENTURE);
    }

    public static void setSpectator(Player p) {
        setGamemode(p, GameMode.SPECTATOR);
    }

    public static void playSound(Player p, Sound sound) {
        if (p == null || sound == null) return;
        p.playSound(p.getLocation(), sound, 1.0f, 1.0f);
    }

    public static void playSound(Player p, Sound sound, float volume, float pitch) {
        if (p == null || sound == null) return;
        p.playSound(p.getLocation(), sound, volume, pitch);
    }

    public static void sendTitle(Player p, String title, String subtitle) {
        if (p == null) return;
        p.sendTitle(title, subtitle, 10, 40, 10);
    }

    public static void sendActionBar(Player p, String message) {
        if (p == null) return;
        p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, net.md_5.bungee.api.chat.TextComponent.fromLegacyText(message));
    }

    public static void toggleLocalMaintence(Player p) {
        toggleLocalMaintence = !toggleLocalMaintence;
        sendMessage(p, toggleLocalMaintence ? "§cDer Wartungsmodus wurde aktiviert." : "§aDer Wartungsmodus wurde deaktiviert.");
    }

    public static void setMaintenance(boolean status) {
        toggleLocalMaintence = status;
    }

    public static boolean isMaintenanceEnabled() {
        return toggleLocalMaintence;
    }

    public static void enableMaintenance() {
        setMaintenance(true);
    }

    public static void disableMaintenance() {
        setMaintenance(false);
    }
}
