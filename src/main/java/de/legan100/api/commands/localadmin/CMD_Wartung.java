
package de.legan100.api.commands.localadmin;

import de.legan100.api.utils.FileManager;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;

public class CMD_Wartung implements CommandExecutor {

    private static boolean isWartung = false;

    private static final File FILE =
            new File("plugins/API/wartung.yml");

    // ==========================================
    // WARTUNGSMODUS LADEN
    // ==========================================

    public static void loadMaintenance() {

        if (!FILE.getParentFile().exists()) {
            FILE.getParentFile().mkdirs();
        }

        YamlConfiguration cfg =
                YamlConfiguration.loadConfiguration(FILE);

        isWartung = cfg.getBoolean("Wartung.Enabled", false);
    }

    // ==========================================
    // WARTUNGSMODUS SPEICHERN
    // ==========================================

    private static void saveMaintenance() {

        YamlConfiguration cfg =
                YamlConfiguration.loadConfiguration(FILE);

        cfg.set("Wartung.Enabled", isWartung);

        try {
            cfg.save(FILE);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ==========================================
    // GETTER / SETTER
    // ==========================================

    public static boolean isWartung() {
        return isWartung;
    }

    public static void setWartung(boolean status) {
        isWartung = status;
        saveMaintenance();
    }

    // ==========================================
    // COMMAND
    // ==========================================

    @Override
    public boolean onCommand(CommandSender sender,
                             Command command,
                             String label,
                             String[] args) {

        if (!sender.hasPermission("system.vorstand")) {
            sender.sendMessage(
                    FileManager.getPrefix() +
                            FileManager.getMessage("message.noPerms")
            );
            return true;
        }

        if (args.length > 0) {

            if (args[0].equalsIgnoreCase("on")) {
                setWartung(true);

                sender.sendMessage(
                        FileManager.getPrefix() +
                                "§cDer Wartungsmodus wurde aktiviert."
                );

            } else if (args[0].equalsIgnoreCase("off")) {
                setWartung(false);

                sender.sendMessage(
                        FileManager.getPrefix() +
                                "§aDer Wartungsmodus wurde deaktiviert."
                );

            } else if (args[0].equalsIgnoreCase("status")) {

                sender.sendMessage(
                        FileManager.getPrefix() +
                                "Wartungsmodus: " +
                                (isWartung ? "§aAktiv" : "§cInaktiv")
                );

            } else {
                sender.sendMessage(
                        FileManager.getPrefix() +
                                "§cNutze /wartung [on/off/status]"
                );
            }

            return true;
        }

        // Ohne Argumente umschalten
        setWartung(!isWartung);

        sender.sendMessage(
                FileManager.getPrefix() +
                        (isWartung
                                ? "§cDer Wartungsmodus wurde aktiviert."
                                : "§aDer Wartungsmodus wurde deaktiviert.")
        );

        return true;
    }
}
