package com.familylink.listeners;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import com.familylink.utils.LocationUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.Map;
import java.util.UUID;

/**
 * Handles player respawn events for family members
 * - Respawns child near parent if enabled
 */
public class RespawnListener implements Listener {

    private final FamilyLink plugin;

    public RespawnListener(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player child = event.getPlayer();

        // Check for pending respawn near parent
        UUID parentUuid = plugin.getFamilyManager().getPendingRespawn(child.getUniqueId());
        if (parentUuid == null) {
            return;
        }

        Player parent = Bukkit.getPlayer(parentUuid);
        if (parent == null || !parent.isOnline()) {
            return;
        }

        // Get family member for radius setting
        FamilyMember member = plugin.getFamilyManager().getMember(child.getUniqueId());
        if (member == null) {
            return;
        }

        int radius = member.getDeathRespawnRadius();
        int attempts = plugin.getConfig().getInt("death-respawn.safe-location-attempts", 10);

        // Find safe location near parent
        Location safeLoc = LocationUtils.findSafeLocation(parent.getLocation(), radius, attempts);

        if (safeLoc != null) {
            event.setRespawnLocation(safeLoc);

            // Notify child
            child.sendMessage(plugin.getMessage("respawned-near-parent"));

            // Notify parent
            parent.sendMessage(plugin.getMessage("child-respawned-near", Map.of(
                "child", child.getName()
            )));
        }
    }
}
