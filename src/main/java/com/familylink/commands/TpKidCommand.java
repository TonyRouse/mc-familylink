package com.familylink.commands;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * /tpkid command - teleport children
 *
 * Usage:
 *   /tpkid <child>      - teleport child to parent
 *   /tpkid all          - teleport all children to parent
 *   /tpkid goto <child> - teleport parent to child
 */
public class TpKidCommand implements CommandExecutor, TabCompleter {

    private final FamilyLink plugin;

    public TpKidCommand(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player parent)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        // Check permission
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return true;
        }

        // Get family
        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null || family.getChildCount() == 0) {
            parent.sendMessage(plugin.getMessage("family-list-empty"));
            return true;
        }

        if (args.length == 0) {
            sendUsage(parent);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        // Check cooldown
        if (!parent.hasPermission("familylink.bypass.cooldown")) {
            if (plugin.getCooldownManager().isOnCooldown(parent.getUniqueId(), "tpkid")) {
                parent.sendMessage(plugin.getMessage("teleport-cooldown"));
                return true;
            }
        }

        // Handle sub-commands
        switch (subCommand) {
            case "all" -> teleportAll(parent, family);
            case "goto" -> {
                if (args.length < 2) {
                    parent.sendMessage(plugin.getMessage("player-not-found"));
                    return true;
                }
                teleportToChild(parent, family, args[1]);
            }
            default -> teleportChildToParent(parent, family, subCommand);
        }

        return true;
    }

    private void teleportChildToParent(Player parent, Family family, String childName) {
        FamilyMember member = family.getChildByName(childName);
        if (member == null) {
            parent.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", childName)));
            return;
        }

        Player child = member.getPlayer();
        if (child == null || !child.isOnline()) {
            parent.sendMessage(plugin.getMessage("child-offline", Map.of("child", childName)));
            return;
        }

        // Check cross-world
        if (!plugin.getConfig().getBoolean("teleport.cross-world", true)) {
            if (!parent.getWorld().equals(child.getWorld())) {
                parent.sendMessage(plugin.getMessage("child-offline", Map.of("child", childName)));
                return;
            }
        }

        // Teleport
        child.teleport(parent.getLocation());
        child.sendMessage(plugin.getMessage("teleported-by-parent"));
        parent.sendMessage(plugin.getMessage("teleported-child", Map.of("child", child.getName())));

        // Set cooldown
        int cooldown = plugin.getConfig().getInt("teleport.cooldown", 30);
        plugin.getCooldownManager().setCooldown(parent.getUniqueId(), "tpkid", cooldown);
    }

    private void teleportToChild(Player parent, Family family, String childName) {
        FamilyMember member = family.getChildByName(childName);
        if (member == null) {
            parent.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", childName)));
            return;
        }

        Player child = member.getPlayer();
        if (child == null || !child.isOnline()) {
            parent.sendMessage(plugin.getMessage("child-offline", Map.of("child", childName)));
            return;
        }

        // Teleport parent to child
        parent.teleport(child.getLocation());
        parent.sendMessage(plugin.getMessage("teleported-to-child", Map.of("child", child.getName())));

        // Set cooldown
        int cooldown = plugin.getConfig().getInt("teleport.cooldown", 30);
        plugin.getCooldownManager().setCooldown(parent.getUniqueId(), "tpkid", cooldown);
    }

    private void teleportAll(Player parent, Family family) {
        List<Player> onlineChildren = family.getOnlineChildren();
        if (onlineChildren.isEmpty()) {
            parent.sendMessage(plugin.getMessage("no-children-online"));
            return;
        }

        int count = 0;
        for (Player child : onlineChildren) {
            // Check cross-world
            if (!plugin.getConfig().getBoolean("teleport.cross-world", true)) {
                if (!parent.getWorld().equals(child.getWorld())) {
                    continue;
                }
            }

            child.teleport(parent.getLocation());
            child.sendMessage(plugin.getMessage("teleported-by-parent"));
            count++;
        }

        if (count > 0) {
            parent.sendMessage(plugin.getMessage("teleported-all"));

            // Set cooldown
            int cooldown = plugin.getConfig().getInt("teleport.cooldown", 30);
            plugin.getCooldownManager().setCooldown(parent.getUniqueId(), "tpkid", cooldown);
        } else {
            parent.sendMessage(plugin.getMessage("no-children-online"));
        }
    }

    private void sendUsage(Player player) {
        player.sendMessage(plugin.getMiniMessage().deserialize(
            "<yellow>Usage:</yellow>\n" +
            "<gray>/tpkid <child></gray> - Teleport child to you\n" +
            "<gray>/tpkid all</gray> - Teleport all children to you\n" +
            "<gray>/tpkid goto <child></gray> - Teleport to child"
        ));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                 @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player parent)) {
            return List.of();
        }

        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            return List.of();
        }

        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("all");
            completions.add("goto");
            for (FamilyMember child : family.getChildren()) {
                completions.add(child.getChildName());
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("goto")) {
            for (FamilyMember child : family.getChildren()) {
                completions.add(child.getChildName());
            }
        }

        String input = args[args.length - 1].toLowerCase();
        completions.removeIf(s -> !s.toLowerCase().startsWith(input));

        return completions;
    }
}
