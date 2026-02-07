package com.familylink.commands;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * /fc command - family chat
 *
 * Sends a message to all family members (parent + children)
 */
public class FamilyChatCommand implements CommandExecutor {

    private final FamilyLink plugin;

    public FamilyChatCommand(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        // Check if player is in a family
        Family family = plugin.getFamilyManager().getFamilyByParent(player.getUniqueId());
        if (family == null) {
            family = plugin.getFamilyManager().getFamilyByChild(player.getUniqueId());
        }

        if (family == null) {
            player.sendMessage(plugin.getMessage("not-in-family"));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(plugin.getMiniMessage().deserialize(
                "<yellow>Usage: /fc <message></yellow>"
            ));
            return true;
        }

        // Build message
        String message = String.join(" ", args);
        Component chatMessage = plugin.getMessageRaw("chat-format", Map.of(
            "player", player.getName(),
            "message", message
        ));

        // Send to parent
        Player parent = family.getParent();
        if (parent != null && parent.isOnline()) {
            parent.sendMessage(chatMessage);
        }

        // Send to all children
        for (FamilyMember member : family.getChildren()) {
            Player child = member.getPlayer();
            if (child != null && child.isOnline()) {
                child.sendMessage(chatMessage);
            }
        }

        return true;
    }
}
