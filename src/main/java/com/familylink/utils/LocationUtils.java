package com.familylink.utils;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Random;

/**
 * Utility class for location-related operations
 */
public class LocationUtils {

    private static final Random random = new Random();

    /**
     * Find a safe location near the given location
     *
     * @param center    The center location to search around
     * @param radius    The radius to search within
     * @param attempts  Number of attempts to find a safe location
     * @return A safe location, or null if none found
     */
    public static Location findSafeLocation(Location center, int radius, int attempts) {
        World world = center.getWorld();
        if (world == null) {
            return null;
        }

        for (int i = 0; i < attempts; i++) {
            // Random offset within radius
            double offsetX = (random.nextDouble() * 2 - 1) * radius;
            double offsetZ = (random.nextDouble() * 2 - 1) * radius;

            int x = center.getBlockX() + (int) offsetX;
            int z = center.getBlockZ() + (int) offsetZ;

            // Find highest safe Y
            Location testLoc = findSafeY(world, x, center.getBlockY(), z);
            if (testLoc != null) {
                // Copy yaw/pitch from center
                testLoc.setYaw(center.getYaw());
                testLoc.setPitch(center.getPitch());
                return testLoc;
            }
        }

        // Fallback: try the exact center location
        Location centerSafe = findSafeY(world, center.getBlockX(), center.getBlockY(), center.getBlockZ());
        if (centerSafe != null) {
            centerSafe.setYaw(center.getYaw());
            centerSafe.setPitch(center.getPitch());
            return centerSafe;
        }

        return null;
    }

    /**
     * Find a safe Y coordinate at the given X/Z
     */
    private static Location findSafeY(World world, int x, int startY, int z) {
        // Search up and down from startY
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();

        // Search downward first
        for (int y = Math.min(startY, maxY - 2); y >= minY; y--) {
            if (isSafeLocation(world, x, y, z)) {
                return new Location(world, x + 0.5, y, z + 0.5);
            }
        }

        // Search upward
        for (int y = startY + 1; y < maxY - 1; y++) {
            if (isSafeLocation(world, x, y, z)) {
                return new Location(world, x + 0.5, y, z + 0.5);
            }
        }

        return null;
    }

    /**
     * Check if a location is safe to spawn at
     */
    private static boolean isSafeLocation(World world, int x, int y, int z) {
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Block ground = world.getBlockAt(x, y - 1, z);

        // Feet and head must be passable (air, etc.)
        if (!isPassable(feet.getType()) || !isPassable(head.getType())) {
            return false;
        }

        // Ground must be solid and safe
        if (!isSafeGround(ground.getType())) {
            return false;
        }

        return true;
    }

    /**
     * Check if a material is passable (can be walked through)
     */
    private static boolean isPassable(Material material) {
        return material.isAir() ||
               material == Material.WATER ||
               material == Material.SHORT_GRASS ||
               material == Material.TALL_GRASS ||
               material == Material.FERN ||
               material == Material.DEAD_BUSH ||
               material == Material.DANDELION ||
               material == Material.POPPY ||
               material == Material.BLUE_ORCHID ||
               material == Material.ALLIUM ||
               material == Material.AZURE_BLUET ||
               material == Material.RED_TULIP ||
               material == Material.ORANGE_TULIP ||
               material == Material.WHITE_TULIP ||
               material == Material.PINK_TULIP ||
               material == Material.OXEYE_DAISY ||
               material == Material.CORNFLOWER ||
               material == Material.LILY_OF_THE_VALLEY ||
               material == Material.TORCH ||
               material == Material.WALL_TORCH ||
               material == Material.SNOW;
    }

    /**
     * Check if a material is safe to stand on
     */
    private static boolean isSafeGround(Material material) {
        // Must be solid
        if (!material.isSolid()) {
            return false;
        }

        // Not dangerous blocks
        return material != Material.LAVA &&
               material != Material.FIRE &&
               material != Material.SOUL_FIRE &&
               material != Material.CAMPFIRE &&
               material != Material.SOUL_CAMPFIRE &&
               material != Material.MAGMA_BLOCK &&
               material != Material.CACTUS &&
               material != Material.SWEET_BERRY_BUSH &&
               material != Material.WITHER_ROSE &&
               material != Material.POINTED_DRIPSTONE;
    }

    /**
     * Calculate distance between two locations (2D, ignores Y)
     */
    public static double distance2D(Location loc1, Location loc2) {
        if (loc1.getWorld() != loc2.getWorld()) {
            return Double.MAX_VALUE;
        }

        double dx = loc1.getX() - loc2.getX();
        double dz = loc1.getZ() - loc2.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
