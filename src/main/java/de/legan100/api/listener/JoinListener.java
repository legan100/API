package de.legan100.api.listener;

import de.legan100.api.api.MoneyAPI;
import de.legan100.api.commands.localadmin.CMD_Wartung;
import de.legan100.api.utils.FileManager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class JoinListener implements Listener {

    private final MoneyAPI moneyAPI = new MoneyAPI();

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {

        Player p = e.getPlayer();

        // Startgeld für neue Spieler
        if (!p.hasPlayedBefore() && Bukkit.getPort() == 1024) {
            moneyAPI.addMoney(p.getUniqueId(), 1001);
        }

        // Wartungsmodus überprüfen
        if (CMD_Wartung.isWartung()) {

            if (p.hasPermission("system.team")) {
                p.sendMessage(
                        FileManager.getPrefix() +
                                FileManager.getMessage(
                                        "message.wartung.team",
                                        "§cDer Wartungsmodus ist aktiviert."
                                )
                );

            } else if (!p.isWhitelisted()) {

                p.kickPlayer(
                        "\n\n§cZurzeit befinden wir uns im Wartungsmodus.\n\n" +
                                "§aAllerdings freuen wir uns, wenn wir dich auf unserem " +
                                "TeamSpeak LegendenArmy.de begrüßen dürfen."
                );

                return;
            }
        }

        // Teamnachricht bei deaktiviertem Wartungsmodus
        if (!CMD_Wartung.isWartung()
                && p.hasPermission("system.team")) {

            p.sendMessage(
                    FileManager.getPrefix() +
                            FileManager.getMessage(
                                    "message.wartung.deaktiviert",
                                    "§aDer Wartungsmodus ist deaktiviert."
                            )
            );
        }
    }
}
