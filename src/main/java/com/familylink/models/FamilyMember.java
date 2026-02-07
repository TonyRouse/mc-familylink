package com.familylink.models;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * Represents a child in a family group
 */
public class FamilyMember {

    private final int id;
    private final int familyId;
    private final UUID childUuid;
    private String childName;
    private boolean deathRespawnEnabled;
    private int deathRespawnRadius;
    private boolean proximityAlertEnabled;
    private int proximityAlertDistance;
    private final long joinedAt;

    // Transient state (not persisted)
    private boolean proximityAlertTriggered = false;

    public FamilyMember(int id, int familyId, UUID childUuid, String childName) {
        this.id = id;
        this.familyId = familyId;
        this.childUuid = childUuid;
        this.childName = childName;
        this.deathRespawnEnabled = false;
        this.deathRespawnRadius = 10;
        this.proximityAlertEnabled = false;
        this.proximityAlertDistance = 1000;
        this.joinedAt = System.currentTimeMillis();
    }

    public FamilyMember(int id, int familyId, UUID childUuid, String childName,
                        boolean deathRespawnEnabled, int deathRespawnRadius,
                        boolean proximityAlertEnabled, int proximityAlertDistance,
                        long joinedAt) {
        this.id = id;
        this.familyId = familyId;
        this.childUuid = childUuid;
        this.childName = childName;
        this.deathRespawnEnabled = deathRespawnEnabled;
        this.deathRespawnRadius = deathRespawnRadius;
        this.proximityAlertEnabled = proximityAlertEnabled;
        this.proximityAlertDistance = proximityAlertDistance;
        this.joinedAt = joinedAt;
    }

    public int getId() {
        return id;
    }

    public int getFamilyId() {
        return familyId;
    }

    public UUID getChildUuid() {
        return childUuid;
    }

    public String getChildName() {
        return childName;
    }

    public void setChildName(String childName) {
        this.childName = childName;
    }

    public Player getPlayer() {
        return Bukkit.getPlayer(childUuid);
    }

    public boolean isOnline() {
        Player player = getPlayer();
        return player != null && player.isOnline();
    }

    // Death respawn settings

    public boolean isDeathRespawnEnabled() {
        return deathRespawnEnabled;
    }

    public void setDeathRespawnEnabled(boolean enabled) {
        this.deathRespawnEnabled = enabled;
    }

    public int getDeathRespawnRadius() {
        return deathRespawnRadius;
    }

    public void setDeathRespawnRadius(int radius) {
        this.deathRespawnRadius = radius;
    }

    // Proximity alert settings

    public boolean isProximityAlertEnabled() {
        return proximityAlertEnabled;
    }

    public void setProximityAlertEnabled(boolean enabled) {
        this.proximityAlertEnabled = enabled;
        if (!enabled) {
            this.proximityAlertTriggered = false;
        }
    }

    public int getProximityAlertDistance() {
        return proximityAlertDistance;
    }

    public void setProximityAlertDistance(int distance) {
        this.proximityAlertDistance = distance;
    }

    public boolean isProximityAlertTriggered() {
        return proximityAlertTriggered;
    }

    public void setProximityAlertTriggered(boolean triggered) {
        this.proximityAlertTriggered = triggered;
    }

    public long getJoinedAt() {
        return joinedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FamilyMember that = (FamilyMember) o;
        return Objects.equals(childUuid, that.childUuid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(childUuid);
    }
}
