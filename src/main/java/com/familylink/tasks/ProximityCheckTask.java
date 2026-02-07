package com.familylink.tasks;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyMember;
import com.familylink.utils.LocationUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;

/**
 * Periodically checks if children with proximity alerts enabled
 * have wandered too far from the family home
 */
public class ProximityCheckTask extends BukkitRunnable {

    private final FamilyLink plugin;

    public ProximityCheckTask(FamilyLink plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        for (Family family : plugin.getFamilyManager().getAllFamilies()) {
            // Skip if no home set
            if (!family.hasHome()) {
                continue;
            }

            // Skip if parent not online
            Player parent = family.getParent();
            if (parent == null || !parent.isOnline()) {
                continue;
            }

            Location home = family.getHome();

            // Check each child with proximity alerts enabled
            for (FamilyMember member : family.getChildren()) {
                if (!member.isProximityAlertEnabled()) {
                    continue;
                }

                Player child = member.getPlayer();
                if (child == null || !child.isOnline()) {
                    continue;
                }

                // Skip if in different world
                if (!child.getWorld().equals(home.getWorld())) {
                    continue;
                }

                double distance = LocationUtils.distance2D(child.getLocation(), home);
                int alertDistance = member.getProximityAlertDistance();

                if (distance > alertDistance) {
                    // Only alert once per "session" until they return
                    if (!member.isProximityAlertTriggered()) {
                        member.setProximityAlertTriggered(true);

                        parent.sendMessage(plugin.getMessage("proximity-alert", Map.of(
                            "child", child.getName(),
                            "distance", String.valueOf((int) distance)
                        )));
                    }
                } else {
                    // Reset trigger when they return
                    if (member.isProximityAlertTriggered()) {
                        member.setProximityAlertTriggered(false);
                    }
                }
            }
        }
    }
}
