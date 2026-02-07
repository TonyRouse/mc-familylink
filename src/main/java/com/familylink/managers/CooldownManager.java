package com.familylink.managers;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages cooldowns for various actions
 */
public class CooldownManager {

    // Map of player UUID -> Map of action -> expiry time
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    /**
     * Check if a player is on cooldown for an action
     */
    public boolean isOnCooldown(UUID playerUuid, String action) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerUuid);
        if (playerCooldowns == null) {
            return false;
        }

        Long expiry = playerCooldowns.get(action);
        if (expiry == null) {
            return false;
        }

        if (System.currentTimeMillis() > expiry) {
            playerCooldowns.remove(action);
            return false;
        }

        return true;
    }

    /**
     * Get remaining cooldown time in seconds
     */
    public long getRemainingCooldown(UUID playerUuid, String action) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerUuid);
        if (playerCooldowns == null) {
            return 0;
        }

        Long expiry = playerCooldowns.get(action);
        if (expiry == null) {
            return 0;
        }

        long remaining = (expiry - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    /**
     * Set a cooldown for a player action
     */
    public void setCooldown(UUID playerUuid, String action, int seconds) {
        if (seconds <= 0) {
            return;
        }

        cooldowns.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>())
                .put(action, System.currentTimeMillis() + (seconds * 1000L));
    }

    /**
     * Clear a specific cooldown
     */
    public void clearCooldown(UUID playerUuid, String action) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerUuid);
        if (playerCooldowns != null) {
            playerCooldowns.remove(action);
        }
    }

    /**
     * Clear all cooldowns for a player
     */
    public void clearAllCooldowns(UUID playerUuid) {
        cooldowns.remove(playerUuid);
    }

    /**
     * Clean up expired cooldowns (call periodically if needed)
     */
    public void cleanup() {
        long now = System.currentTimeMillis();
        cooldowns.forEach((uuid, actions) -> {
            actions.entrySet().removeIf(entry -> now > entry.getValue());
        });
        cooldowns.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }
}
