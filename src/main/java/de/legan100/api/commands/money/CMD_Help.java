package de.legan100.api.commands.money;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CMD_Help implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String [] args) {
        if(sender instanceof Player p) {
            if(p.hasPermission("system.spieler")) {
                p.sendMessage("*-*-*-*- [HELP] -*-*-*-*");
                p.sendMessage("/money - Zeigt an, wie viel Geld du hast");

            }
        }
        return false;
    }
}
