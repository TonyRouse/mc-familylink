package com.familylink.listeners;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Map;

/**
 * Handles player death events for family members
 * - Notifies parent of child death
 * - Queues respawn near parent if enabled
 */
public class DeathListener implements Listener {

    private final FamilyLink plugin;

    public DeathListener(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player child = event.getEntity();

        // Check if this player is a child in a family
        Family family = plugin.getFamilyManager().getFamilyByChild(child.getUniqueId());
        if (family == null) {
            return;
        }

        FamilyMember member = family.getChild(child.getUniqueId());
        if (member == null) {
            return;
        }

        Player parent = family.getParent();

        // Death notification
        if (parent != null && parent.isOnline()) {
            if (plugin.getConfig().getBoolean("notifications.death", true)) {
                sendDeathNotification(parent, child, event);
            }
        }

        // Queue respawn near parent if enabled
        if (member.isDeathRespawnEnabled() && parent != null && parent.isOnline()) {
            // Only if in same world
            if (parent.getWorld().equals(child.getWorld())) {
                plugin.getFamilyManager().queueRespawnNearParent(child.getUniqueId(), family.getParentUuid());
            }
        }
    }

    private void sendDeathNotification(Player parent, Player child, PlayerDeathEvent event) {
        Location loc = child.getLocation();
        String locationStr = String.format("%d, %d, %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        String worldName = loc.getWorld() != null ? loc.getWorld().getName() : "unknown";

        // Get death cause
        String cause = "unknown";
        Component deathMessage = event.deathMessage();
        if (deathMessage != null) {
            // Try to extract a simple cause
            String msg = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(deathMessage);
            if (msg.contains(child.getName())) {
                cause = msg.replace(child.getName() + " ", "");
            } else {
                cause = msg;
            }
        }

        Map<String, String> placeholders = Map.of(
            "child", child.getName(),
            "cause", cause,
            "location", locationStr,
            "world", worldName
        );

        parent.sendMessage(plugin.getMessage("child-died", placeholders));

        // Clickable teleport option
        if (plugin.getConfig().getBoolean("notifications.death-clickable", true)) {
            parent.sendMessage(plugin.getMessageRaw("child-died-click", placeholders));
        }
    }
}
