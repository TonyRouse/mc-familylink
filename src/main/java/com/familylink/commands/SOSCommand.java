package com.familylink.commands;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * /sos command - panic button for children
 *
 * Sends an alert to the parent with location and clickable teleport
 */
public class SOSCommand implements CommandExecutor {

    private final FamilyLink plugin;

    public SOSCommand(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player child)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        // Check if child is in a family
        Family family = plugin.getFamilyManager().getFamilyByChild(child.getUniqueId());
        if (family == null) {
            child.sendMessage(plugin.getMessage("not-in-family"));
            return true;
        }

        // Check cooldown
        if (plugin.getCooldownManager().isOnCooldown(child.getUniqueId(), "sos")) {
            child.sendMessage(plugin.getMessage("sos-cooldown"));
            return true;
        }

        // Check if parent is online
        Player parent = family.getParent();
        if (parent == null || !parent.isOnline()) {
            child.sendMessage(plugin.getMessage("sos-parent-offline"));
            return true;
        }

        // Get location info
        Location loc = child.getLocation();
        String locationStr = String.format("%d, %d, %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        String worldName = loc.getWorld() != null ? loc.getWorld().getName() : "unknown";

        Map<String, String> placeholders = Map.of(
            "child", child.getName(),
            "location", locationStr,
            "world", worldName
        );

        // Send alert to parent
        Component alertMessage = plugin.getMessageRaw("sos-alert", placeholders);
        Component clickMessage = plugin.getMessageRaw("sos-click", placeholders);

        parent.sendMessage(alertMessage);
        parent.sendMessage(clickMessage);

        // Send actionbar
        parent.sendActionBar(plugin.getMiniMessage().deserialize(
            "<red><bold>SOS!</bold></red> <yellow>" + child.getName() + " needs help!</yellow>"
        ));

        // Play sound
        try {
            String soundName = plugin.getConfig().getString("sos.sound", "BLOCK_NOTE_BLOCK_PLING");
            float pitch = (float) plugin.getConfig().getDouble("sos.sound-pitch", 2.0);
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            parent.playSound(parent.getLocation(), sound, 1.0f, pitch);
        } catch (IllegalArgumentException e) {
            // Invalid sound, use default
            parent.playSound(parent.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
        }

        // Confirm to child
        child.sendMessage(plugin.getMessage("sos-sent"));

        // Set cooldown
        int cooldown = plugin.getConfig().getInt("sos.cooldown", 60);
        plugin.getCooldownManager().setCooldown(child.getUniqueId(), "sos", cooldown);

        return true;
    }
}
