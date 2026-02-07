package com.familylink.commands;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyInvite;
import com.familylink.models.FamilyMember;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * /family command - main family management command
 *
 * Subcommands:
 *   invite <player>           - Invite a player to your family
 *   accept                    - Accept a pending invite
 *   deny                      - Deny a pending invite
 *   leave                     - Leave your family (child only)
 *   kick <child>              - Remove a child from family (parent only)
 *   list                      - List family members
 *   home                      - Teleport to family home
 *   home <child>              - Teleport child to family home (parent only)
 *   sethome                   - Set family home (parent only)
 *   locate <child>            - Get child's location (parent only)
 *   deathspawn <child> on/off - Toggle death respawn (parent only)
 *   proximity <child> on/off  - Toggle proximity alerts (parent only)
 */
public class FamilyCommand implements CommandExecutor, TabCompleter {

    private final FamilyLink plugin;
    private static final List<String> SUBCOMMANDS = Arrays.asList(
        "invite", "accept", "deny", "leave", "kick", "list",
        "home", "sethome", "locate", "deathspawn", "proximity", "chat"
    );

    public FamilyCommand(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);

        switch (subCommand) {
            case "invite" -> handleInvite(player, subArgs);
            case "accept" -> handleAccept(player);
            case "deny" -> handleDeny(player);
            case "leave" -> handleLeave(player);
            case "kick" -> handleKick(player, subArgs);
            case "list" -> handleList(player);
            case "home" -> handleHome(player, subArgs);
            case "sethome" -> handleSetHome(player);
            case "locate" -> handleLocate(player, subArgs);
            case "deathspawn" -> handleDeathSpawn(player, subArgs);
            case "proximity" -> handleProximity(player, subArgs);
            case "chat" -> handleChat(player, subArgs);
            default -> sendHelp(player);
        }

        return true;
    }

    private void handleInvite(Player parent, String[] args) {
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return;
        }

        if (args.length == 0) {
            parent.sendMessage(plugin.getMiniMessage().deserialize("<yellow>Usage: /family invite <player></yellow>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            parent.sendMessage(plugin.getMessage("player-not-found"));
            return;
        }

        if (target.equals(parent)) {
            parent.sendMessage(plugin.getMessage("player-not-found"));
            return;
        }

        if (plugin.getFamilyManager().isInFamily(target.getUniqueId())) {
            parent.sendMessage(plugin.getMessage("already-in-family", Map.of("player", target.getName())));
            return;
        }

        if (plugin.getFamilyManager().getInvite(target.getUniqueId()) != null) {
            parent.sendMessage(plugin.getMessage("already-invited"));
            return;
        }

        if (plugin.getFamilyManager().sendInvite(parent, target)) {
            parent.sendMessage(plugin.getMessage("invite-sent", Map.of("player", target.getName())));
            target.sendMessage(plugin.getMessage("invite-received", Map.of("parent", parent.getName())));
        }
    }

    private void handleAccept(Player child) {
        FamilyInvite invite = plugin.getFamilyManager().getInvite(child.getUniqueId());
        if (invite == null) {
            child.sendMessage(plugin.getMessage("no-pending-invite"));
            return;
        }

        if (invite.isExpired()) {
            plugin.getFamilyManager().denyInvite(child.getUniqueId());
            child.sendMessage(plugin.getMessage("invite-expired"));
            return;
        }

        if (plugin.getFamilyManager().acceptInvite(child)) {
            child.sendMessage(plugin.getMessage("invite-accepted-child", Map.of("parent", invite.getParentName())));

            Player parent = Bukkit.getPlayer(invite.getParentUuid());
            if (parent != null && parent.isOnline()) {
                parent.sendMessage(plugin.getMessage("invite-accepted", Map.of("child", child.getName())));
            }
        }
    }

    private void handleDeny(Player child) {
        FamilyInvite invite = plugin.getFamilyManager().getInvite(child.getUniqueId());
        if (invite == null) {
            child.sendMessage(plugin.getMessage("no-pending-invite"));
            return;
        }

        plugin.getFamilyManager().denyInvite(child.getUniqueId());
        child.sendMessage(plugin.getMessage("invite-denied-child"));

        Player parent = Bukkit.getPlayer(invite.getParentUuid());
        if (parent != null && parent.isOnline()) {
            parent.sendMessage(plugin.getMessage("invite-denied", Map.of("child", child.getName())));
        }
    }

    private void handleLeave(Player child) {
        Family family = plugin.getFamilyManager().getFamilyByChild(child.getUniqueId());
        if (family == null) {
            child.sendMessage(plugin.getMessage("not-in-family"));
            return;
        }

        plugin.getFamilyManager().removeChild(child.getUniqueId());
        child.sendMessage(plugin.getMessage("family-left-child"));

        Player parent = family.getParent();
        if (parent != null && parent.isOnline()) {
            parent.sendMessage(plugin.getMessage("family-left", Map.of("child", child.getName())));
        }
    }

    private void handleKick(Player parent, String[] args) {
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return;
        }

        if (args.length == 0) {
            parent.sendMessage(plugin.getMiniMessage().deserialize("<yellow>Usage: /family kick <child></yellow>"));
            return;
        }

        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            parent.sendMessage(plugin.getMessage("family-list-empty"));
            return;
        }

        FamilyMember member = family.getChildByName(args[0]);
        if (member == null) {
            parent.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", args[0])));
            return;
        }

        plugin.getFamilyManager().removeChild(member.getChildUuid());
        parent.sendMessage(plugin.getMessage("child-kicked", Map.of("child", member.getChildName())));

        Player child = member.getPlayer();
        if (child != null && child.isOnline()) {
            child.sendMessage(plugin.getMessage("family-kicked"));
        }
    }

    private void handleList(Player player) {
        Family family = plugin.getFamilyManager().getFamilyByParent(player.getUniqueId());
        if (family == null) {
            family = plugin.getFamilyManager().getFamilyByChild(player.getUniqueId());
        }

        if (family == null) {
            player.sendMessage(plugin.getMessage("not-in-family"));
            return;
        }

        player.sendMessage(plugin.getMessage("family-list-header"));

        if (family.getChildCount() == 0) {
            player.sendMessage(plugin.getMessage("family-list-empty"));
            return;
        }

        for (FamilyMember member : family.getChildren()) {
            String status = member.isOnline() ?
                plugin.getMessageRaw("family-list-online", Map.of()).toString() :
                plugin.getMessageRaw("family-list-offline", Map.of()).toString();

            player.sendMessage(plugin.getMessage("family-list-child", Map.of(
                "child", member.getChildName(),
                "status", member.isOnline() ? "(online)" : "(offline)"
            )));
        }
    }

    private void handleHome(Player player, String[] args) {
        Family family = plugin.getFamilyManager().getFamilyByParent(player.getUniqueId());
        boolean isParent = family != null;

        if (!isParent) {
            family = plugin.getFamilyManager().getFamilyByChild(player.getUniqueId());
        }

        if (family == null) {
            player.sendMessage(plugin.getMessage("not-in-family"));
            return;
        }

        if (!family.hasHome()) {
            player.sendMessage(plugin.getMessage("home-not-set"));
            return;
        }

        // If parent and specified child name
        if (isParent && args.length > 0) {
            FamilyMember member = family.getChildByName(args[0]);
            if (member == null) {
                player.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", args[0])));
                return;
            }

            Player child = member.getPlayer();
            if (child == null || !child.isOnline()) {
                player.sendMessage(plugin.getMessage("child-offline", Map.of("child", args[0])));
                return;
            }

            child.teleport(family.getHome());
            child.sendMessage(plugin.getMessage("home-teleported"));
            player.sendMessage(plugin.getMessage("home-teleported-child", Map.of("child", child.getName())));
        } else {
            player.teleport(family.getHome());
            player.sendMessage(plugin.getMessage("home-teleported"));
        }
    }

    private void handleSetHome(Player parent) {
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return;
        }

        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            family = plugin.getFamilyManager().createFamily(parent);
        }

        plugin.getFamilyManager().setFamilyHome(family, parent.getLocation());
        parent.sendMessage(plugin.getMessage("home-set"));
    }

    private void handleLocate(Player parent, String[] args) {
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return;
        }

        if (args.length == 0) {
            parent.sendMessage(plugin.getMiniMessage().deserialize("<yellow>Usage: /family locate <child></yellow>"));
            return;
        }

        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            parent.sendMessage(plugin.getMessage("family-list-empty"));
            return;
        }

        FamilyMember member = family.getChildByName(args[0]);
        if (member == null) {
            parent.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", args[0])));
            return;
        }

        Player child = member.getPlayer();
        if (child == null || !child.isOnline()) {
            parent.sendMessage(plugin.getMessage("child-offline", Map.of("child", args[0])));
            return;
        }

        Location loc = child.getLocation();
        String locationStr = String.format("%d, %d, %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        String worldName = loc.getWorld() != null ? loc.getWorld().getName() : "unknown";
        int distance = (int) parent.getLocation().distance(loc);

        parent.sendMessage(plugin.getMessage("locate-child", Map.of(
            "child", child.getName(),
            "location", locationStr,
            "world", worldName,
            "distance", String.valueOf(distance)
        )));
    }

    private void handleDeathSpawn(Player parent, String[] args) {
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return;
        }

        if (args.length < 2) {
            parent.sendMessage(plugin.getMiniMessage().deserialize(
                "<yellow>Usage: /family deathspawn <child> <on|off|radius></yellow>"
            ));
            return;
        }

        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            parent.sendMessage(plugin.getMessage("family-list-empty"));
            return;
        }

        FamilyMember member = family.getChildByName(args[0]);
        if (member == null) {
            parent.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", args[0])));
            return;
        }

        String action = args[1].toLowerCase();
        switch (action) {
            case "on" -> {
                member.setDeathRespawnEnabled(true);
                plugin.getFamilyManager().updateMember(member);
                parent.sendMessage(plugin.getMessage("deathspawn-enabled", Map.of(
                    "child", member.getChildName(),
                    "distance", String.valueOf(member.getDeathRespawnRadius())
                )));
            }
            case "off" -> {
                member.setDeathRespawnEnabled(false);
                plugin.getFamilyManager().updateMember(member);
                parent.sendMessage(plugin.getMessage("deathspawn-disabled", Map.of(
                    "child", member.getChildName()
                )));
            }
            default -> {
                try {
                    int radius = Integer.parseInt(action);
                    int maxRadius = plugin.getConfig().getInt("death-respawn.max-radius", 50);
                    radius = Math.min(radius, maxRadius);
                    radius = Math.max(radius, 1);

                    member.setDeathRespawnRadius(radius);
                    member.setDeathRespawnEnabled(true);
                    plugin.getFamilyManager().updateMember(member);
                    parent.sendMessage(plugin.getMessage("deathspawn-enabled", Map.of(
                        "child", member.getChildName(),
                        "distance", String.valueOf(radius)
                    )));
                } catch (NumberFormatException e) {
                    parent.sendMessage(plugin.getMiniMessage().deserialize(
                        "<yellow>Usage: /family deathspawn <child> <on|off|radius></yellow>"
                    ));
                }
            }
        }
    }

    private void handleProximity(Player parent, String[] args) {
        if (!parent.hasPermission("familylink.parent")) {
            parent.sendMessage(plugin.getMessage("not-a-parent"));
            return;
        }

        if (args.length < 2) {
            parent.sendMessage(plugin.getMiniMessage().deserialize(
                "<yellow>Usage: /family proximity <child> <on|off|distance></yellow>"
            ));
            return;
        }

        Family family = plugin.getFamilyManager().getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            parent.sendMessage(plugin.getMessage("family-list-empty"));
            return;
        }

        FamilyMember member = family.getChildByName(args[0]);
        if (member == null) {
            parent.sendMessage(plugin.getMessage("child-not-yours", Map.of("player", args[0])));
            return;
        }

        String action = args[1].toLowerCase();
        switch (action) {
            case "on" -> {
                member.setProximityAlertEnabled(true);
                plugin.getFamilyManager().updateMember(member);
                parent.sendMessage(plugin.getMessage("proximity-enabled", Map.of(
                    "child", member.getChildName(),
                    "distance", String.valueOf(member.getProximityAlertDistance())
                )));
            }
            case "off" -> {
                member.setProximityAlertEnabled(false);
                plugin.getFamilyManager().updateMember(member);
                parent.sendMessage(plugin.getMessage("proximity-disabled", Map.of(
                    "child", member.getChildName()
                )));
            }
            default -> {
                try {
                    int distance = Integer.parseInt(action);
                    distance = Math.max(distance, 100);

                    member.setProximityAlertDistance(distance);
                    member.setProximityAlertEnabled(true);
                    plugin.getFamilyManager().updateMember(member);
                    parent.sendMessage(plugin.getMessage("proximity-enabled", Map.of(
                        "child", member.getChildName(),
                        "distance", String.valueOf(distance)
                    )));
                } catch (NumberFormatException e) {
                    parent.sendMessage(plugin.getMiniMessage().deserialize(
                        "<yellow>Usage: /family proximity <child> <on|off|distance></yellow>"
                    ));
                }
            }
        }
    }

    private void handleChat(Player player, String[] args) {
        if (args.length == 0) {
            player.sendMessage(plugin.getMiniMessage().deserialize("<yellow>Usage: /family chat <message></yellow>"));
            return;
        }

        // Delegate to FamilyChatCommand logic
        Family family = plugin.getFamilyManager().getFamilyByParent(player.getUniqueId());
        if (family == null) {
            family = plugin.getFamilyManager().getFamilyByChild(player.getUniqueId());
        }

        if (family == null) {
            player.sendMessage(plugin.getMessage("not-in-family"));
            return;
        }

        String message = String.join(" ", args);
        Component chatMessage = plugin.getMessageRaw("chat-format", Map.of(
            "player", player.getName(),
            "message", message
        ));

        Player parent = family.getParent();
        if (parent != null && parent.isOnline()) {
            parent.sendMessage(chatMessage);
        }

        for (FamilyMember member : family.getChildren()) {
            Player child = member.getPlayer();
            if (child != null && child.isOnline()) {
                child.sendMessage(chatMessage);
            }
        }
    }

    private void sendHelp(Player player) {
        boolean isParent = player.hasPermission("familylink.parent");

        Component help = plugin.getMiniMessage().deserialize(
            "<green><bold>FamilyLink Commands</bold></green>\n" +
            (isParent ? "<gray>/family invite <player></gray> - Invite to family\n" : "") +
            "<gray>/family accept</gray> - Accept invite\n" +
            "<gray>/family deny</gray> - Deny invite\n" +
            "<gray>/family leave</gray> - Leave family\n" +
            (isParent ? "<gray>/family kick <child></gray> - Remove from family\n" : "") +
            "<gray>/family list</gray> - List family members\n" +
            "<gray>/family home</gray> - Teleport to family home\n" +
            (isParent ? "<gray>/family home <child></gray> - Send child home\n" : "") +
            (isParent ? "<gray>/family sethome</gray> - Set family home\n" : "") +
            (isParent ? "<gray>/family locate <child></gray> - Find child\n" : "") +
            (isParent ? "<gray>/family deathspawn <child> on/off</gray> - Death respawn\n" : "") +
            (isParent ? "<gray>/family proximity <child> on/off</gray> - Proximity alerts\n" : "") +
            "<gray>/fc <message></gray> - Family chat"
        );

        player.sendMessage(help);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                 @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }

        List<String> completions = new ArrayList<>();
        boolean isParent = player.hasPermission("familylink.parent");

        if (args.length == 1) {
            completions.addAll(SUBCOMMANDS);
            if (!isParent) {
                completions.removeAll(Arrays.asList("invite", "kick", "sethome", "locate", "deathspawn", "proximity"));
            }
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase();
            Family family = plugin.getFamilyManager().getFamilyByParent(player.getUniqueId());

            switch (sub) {
                case "invite" -> {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        if (!p.equals(player) && !plugin.getFamilyManager().isInFamily(p.getUniqueId())) {
                            completions.add(p.getName());
                        }
                    }
                }
                case "kick", "home", "locate", "deathspawn", "proximity" -> {
                    if (family != null) {
                        for (FamilyMember child : family.getChildren()) {
                            completions.add(child.getChildName());
                        }
                    }
                }
            }
        } else if (args.length == 3) {
            String sub = args[0].toLowerCase();
            if (sub.equals("deathspawn") || sub.equals("proximity")) {
                completions.addAll(Arrays.asList("on", "off"));
            }
        }

        String input = args[args.length - 1].toLowerCase();
        completions.removeIf(s -> !s.toLowerCase().startsWith(input));

        return completions;
    }
}
