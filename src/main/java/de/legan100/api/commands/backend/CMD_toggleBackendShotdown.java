package de.legan100.api.commands.backend;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.io.File;

public class CMD_toggleBackendShotdown implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender,  Command cmd, String label, String @NotNull [] args) {

        File messageDE = new File("plugins//API//message_de_DE.yml");
        YamlConfiguration cfg1 = YamlConfiguration.loadConfiguration(messageDE);

        if(sender instanceof Player p){
            if(p.hasPermission("backend.admin")){

            }
        }

        return false;
    }


}
