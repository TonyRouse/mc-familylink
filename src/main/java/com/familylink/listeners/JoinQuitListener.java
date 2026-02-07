package com.familylink.listeners;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;

/**
 * Handles player join/quit events for family members
 * - Notifies parent when child joins/leaves
 * - Updates player names if changed
 * - Resets proximity alert triggers on join
 */
public class JoinQuitListener implements Listener {

    private final FamilyLink plugin;

    public JoinQuitListener(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Update player name if changed
        plugin.getFamilyManager().updatePlayerName(player.getUniqueId(), player.getName());

        // Check if this player is a child in a family
        Family family = plugin.getFamilyManager().getFamilyByChild(player.getUniqueId());
        if (family != null) {
            // Reset proximity alert trigger
            FamilyMember member = family.getChild(player.getUniqueId());
            if (member != null) {
                member.setProximityAlertTriggered(false);
            }

            // Notify parent
            if (plugin.getConfig().getBoolean("notifications.login-logout", true)) {
                Player parent = family.getParent();
                if (parent != null && parent.isOnline()) {
                    parent.sendMessage(plugin.getMessage("child-joined", Map.of(
                        "child", player.getName()
                    )));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Check if this player is a child in a family
        Family family = plugin.getFamilyManager().getFamilyByChild(player.getUniqueId());
        if (family != null) {
            // Notify parent
            if (plugin.getConfig().getBoolean("notifications.login-logout", true)) {
                Player parent = family.getParent();
                if (parent != null && parent.isOnline()) {
                    parent.sendMessage(plugin.getMessage("child-left-server", Map.of(
                        "child", player.getName()
                    )));
                }
            }
        }
    }
}
