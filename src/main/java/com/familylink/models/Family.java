package com.familylink.models;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Represents a family group with one parent and multiple children
 */
public class Family {

    private final int id;
    private final UUID parentUuid;
    private String parentName;
    private Location home;
    private final Map<UUID, FamilyMember> children;
    private final long createdAt;

    public Family(int id, UUID parentUuid, String parentName) {
        this.id = id;
        this.parentUuid = parentUuid;
        this.parentName = parentName;
        this.children = new HashMap<>();
        this.createdAt = System.currentTimeMillis();
    }

    public Family(int id, UUID parentUuid, String parentName, Location home, long createdAt) {
        this.id = id;
        this.parentUuid = parentUuid;
        this.parentName = parentName;
        this.home = home;
        this.children = new HashMap<>();
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public UUID getParentUuid() {
        return parentUuid;
    }

    public String getParentName() {
        return parentName;
    }

    public void setParentName(String parentName) {
        this.parentName = parentName;
    }

    public Player getParent() {
        return Bukkit.getPlayer(parentUuid);
    }

    public boolean isParentOnline() {
        Player parent = getParent();
        return parent != null && parent.isOnline();
    }

    public Location getHome() {
        return home;
    }

    public void setHome(Location home) {
        this.home = home;
    }

    public boolean hasHome() {
        return home != null;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    // Children management

    public void addChild(FamilyMember child) {
        children.put(child.getChildUuid(), child);
    }

    public void removeChild(UUID childUuid) {
        children.remove(childUuid);
    }

    public FamilyMember getChild(UUID childUuid) {
        return children.get(childUuid);
    }

    public boolean hasChild(UUID childUuid) {
        return children.containsKey(childUuid);
    }

    public Collection<FamilyMember> getChildren() {
        return children.values();
    }

    public int getChildCount() {
        return children.size();
    }

    /**
     * Get all online children
     */
    public List<Player> getOnlineChildren() {
        List<Player> online = new ArrayList<>();
        for (FamilyMember child : children.values()) {
            Player player = Bukkit.getPlayer(child.getChildUuid());
            if (player != null && player.isOnline()) {
                online.add(player);
            }
        }
        return online;
    }

    /**
     * Check if a child is online
     */
    public boolean isChildOnline(UUID childUuid) {
        Player player = Bukkit.getPlayer(childUuid);
        return player != null && player.isOnline();
    }

    /**
     * Get child by name (case insensitive)
     */
    public FamilyMember getChildByName(String name) {
        for (FamilyMember child : children.values()) {
            if (child.getChildName().equalsIgnoreCase(name)) {
                return child;
            }
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Family family = (Family) o;
        return id == family.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
