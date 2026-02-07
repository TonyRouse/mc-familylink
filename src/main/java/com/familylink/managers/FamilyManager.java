package com.familylink.managers;

import com.familylink.FamilyLink;
import com.familylink.models.Family;
import com.familylink.models.FamilyInvite;
import com.familylink.models.FamilyMember;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages family groups, invites, and pending respawns
 */
public class FamilyManager {

    private final FamilyLink plugin;
    private final DatabaseManager database;

    // Cached data
    private final Map<UUID, Family> familiesByParent = new ConcurrentHashMap<>();
    private final Map<UUID, Family> familiesByChild = new ConcurrentHashMap<>();
    private final Map<UUID, FamilyInvite> pendingInvites = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> pendingRespawns = new ConcurrentHashMap<>(); // childUuid -> parentUuid

    public FamilyManager(FamilyLink plugin, DatabaseManager database) {
        this.plugin = plugin;
        this.database = database;
    }

    /**
     * Load all families from database into memory
     */
    public void loadAllFamilies() {
        familiesByParent.clear();
        familiesByChild.clear();

        List<Family> families = database.getAllFamilies();
        for (Family family : families) {
            // Load members
            List<FamilyMember> members = database.getFamilyMembers(family.getId());
            for (FamilyMember member : members) {
                family.addChild(member);
                familiesByChild.put(member.getChildUuid(), family);
            }
            familiesByParent.put(family.getParentUuid(), family);
        }

        plugin.getLogger().info("Loaded " + families.size() + " families from database.");
    }

    // ============ Family Operations ============

    /**
     * Get family by parent UUID
     */
    public Family getFamilyByParent(UUID parentUuid) {
        return familiesByParent.get(parentUuid);
    }

    /**
     * Get family that a child belongs to
     */
    public Family getFamilyByChild(UUID childUuid) {
        return familiesByChild.get(childUuid);
    }

    /**
     * Check if player is a parent
     */
    public boolean isParent(UUID uuid) {
        return familiesByParent.containsKey(uuid);
    }

    /**
     * Check if player is a child in any family
     */
    public boolean isChild(UUID uuid) {
        return familiesByChild.containsKey(uuid);
    }

    /**
     * Check if player is in any family (as parent or child)
     */
    public boolean isInFamily(UUID uuid) {
        return isParent(uuid) || isChild(uuid);
    }

    /**
     * Create a new family for a parent
     */
    public Family createFamily(Player parent) {
        if (isParent(parent.getUniqueId())) {
            return familiesByParent.get(parent.getUniqueId());
        }

        Family family = database.createFamily(parent.getUniqueId(), parent.getName());
        if (family != null) {
            familiesByParent.put(parent.getUniqueId(), family);
        }
        return family;
    }

    /**
     * Set family home
     */
    public void setFamilyHome(Family family, Location home) {
        family.setHome(home);
        database.updateFamilyHome(family.getId(), home);
    }

    // ============ Invite Operations ============

    /**
     * Send invite to a player
     */
    public boolean sendInvite(Player parent, Player child) {
        // Check if child is already in a family
        if (isInFamily(child.getUniqueId())) {
            return false;
        }

        // Check for existing invite
        if (pendingInvites.containsKey(child.getUniqueId())) {
            return false;
        }

        // Create or get family
        Family family = getFamilyByParent(parent.getUniqueId());
        if (family == null) {
            family = createFamily(parent);
            if (family == null) {
                return false;
            }
        }

        // Check max children
        int maxChildren = plugin.getConfig().getInt("family.max-children", 10);
        if (family.getChildCount() >= maxChildren) {
            return false;
        }

        // Create invite
        int expirySeconds = plugin.getConfig().getInt("family.invite-expiry", 300);
        FamilyInvite invite = new FamilyInvite(parent.getUniqueId(), parent.getName(), child.getUniqueId(), expirySeconds);
        pendingInvites.put(child.getUniqueId(), invite);

        return true;
    }

    /**
     * Get pending invite for a child
     */
    public FamilyInvite getInvite(UUID childUuid) {
        FamilyInvite invite = pendingInvites.get(childUuid);
        if (invite != null && invite.isExpired()) {
            pendingInvites.remove(childUuid);
            return null;
        }
        return invite;
    }

    /**
     * Accept an invite
     */
    public boolean acceptInvite(Player child) {
        FamilyInvite invite = getInvite(child.getUniqueId());
        if (invite == null) {
            return false;
        }

        Family family = getFamilyByParent(invite.getParentUuid());
        if (family == null) {
            pendingInvites.remove(child.getUniqueId());
            return false;
        }

        // Add to database
        FamilyMember member = database.addFamilyMember(family.getId(), child.getUniqueId(), child.getName());
        if (member == null) {
            return false;
        }

        // Update in-memory
        family.addChild(member);
        familiesByChild.put(child.getUniqueId(), family);
        pendingInvites.remove(child.getUniqueId());

        return true;
    }

    /**
     * Deny an invite
     */
    public boolean denyInvite(UUID childUuid) {
        return pendingInvites.remove(childUuid) != null;
    }

    // ============ Member Operations ============

    /**
     * Remove a child from family
     */
    public void removeChild(UUID childUuid) {
        Family family = familiesByChild.get(childUuid);
        if (family != null) {
            family.removeChild(childUuid);
            familiesByChild.remove(childUuid);
            database.removeFamilyMember(childUuid);
        }
    }

    /**
     * Get a family member
     */
    public FamilyMember getMember(UUID childUuid) {
        Family family = familiesByChild.get(childUuid);
        if (family != null) {
            return family.getChild(childUuid);
        }
        return null;
    }

    /**
     * Update a family member's settings
     */
    public void updateMember(FamilyMember member) {
        database.updateFamilyMember(member);
    }

    // ============ Death Respawn ============

    /**
     * Queue a child to respawn near their parent
     */
    public void queueRespawnNearParent(UUID childUuid, UUID parentUuid) {
        pendingRespawns.put(childUuid, parentUuid);
    }

    /**
     * Get and clear pending respawn for a child
     */
    public UUID getPendingRespawn(UUID childUuid) {
        return pendingRespawns.remove(childUuid);
    }

    /**
     * Check if child has pending respawn
     */
    public boolean hasPendingRespawn(UUID childUuid) {
        return pendingRespawns.containsKey(childUuid);
    }

    // ============ Utility ============

    /**
     * Get all families (for proximity checks, etc.)
     */
    public Collection<Family> getAllFamilies() {
        return familiesByParent.values();
    }

    /**
     * Update player name if changed
     */
    public void updatePlayerName(UUID uuid, String newName) {
        // Check if parent
        Family family = familiesByParent.get(uuid);
        if (family != null && !family.getParentName().equals(newName)) {
            family.setParentName(newName);
            // We'd need to add a method to update parent name in DB if needed
        }

        // Check if child
        FamilyMember member = getMember(uuid);
        if (member != null && !member.getChildName().equals(newName)) {
            member.setChildName(newName);
            database.updateFamilyMember(member);
        }
    }
}
