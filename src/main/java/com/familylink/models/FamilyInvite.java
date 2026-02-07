package com.familylink.models;

import java.util.UUID;

/**
 * Represents a pending family invitation
 */
public class FamilyInvite {

    private final UUID parentUuid;
    private final String parentName;
    private final UUID childUuid;
    private final long createdAt;
    private final long expiresAt;

    public FamilyInvite(UUID parentUuid, String parentName, UUID childUuid, long expirySeconds) {
        this.parentUuid = parentUuid;
        this.parentName = parentName;
        this.childUuid = childUuid;
        this.createdAt = System.currentTimeMillis();
        this.expiresAt = createdAt + (expirySeconds * 1000);
    }

    public UUID getParentUuid() {
        return parentUuid;
    }

    public String getParentName() {
        return parentName;
    }

    public UUID getChildUuid() {
        return childUuid;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }

    public long getRemainingSeconds() {
        long remaining = (expiresAt - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }
}
