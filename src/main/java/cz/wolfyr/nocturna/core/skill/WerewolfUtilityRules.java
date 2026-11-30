package cz.wolfyr.nocturna.core.skill;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/**
 * Pure, testable utility rules for Support Line B werewolf skills:
 * Bestial Instincts, Bury, and Tracking.
 */
public final class WerewolfUtilityRules {

    private static final Set<String> BURYABLE_BLOCK_PATHS = Set.of(
            "dirt",
            "grass_block",
            "coarse_dirt",
            "podzol",
            "rooted_dirt",
            "mud",
            "sand",
            "gravel"
    );

    public static int calculateTrackingRange(int werewolfLevel) {
        int clampedLevel = Math.max(1, werewolfLevel);
        return 48 + 6 * clampedLevel;
    }

    /**
     * Returns the translation key for the 8-way cardinal direction from (0,0) toward (dx, dz).
     * In Minecraft: -Z is North, +Z is South, +X is East, -X is West.
     */
    public static String getCardinalDirectionKey(double dx, double dz) {
        double angleDeg = Math.toDegrees(Math.atan2(dx, -dz));
        if (angleDeg < 0.0) {
            angleDeg += 360.0;
        }
        int sector = (int) Math.round(angleDeg / 45.0) % 8;
        return switch (sector) {
            case 0 -> "direction.nocturna.n";
            case 1 -> "direction.nocturna.ne";
            case 2 -> "direction.nocturna.e";
            case 3 -> "direction.nocturna.se";
            case 4 -> "direction.nocturna.s";
            case 5 -> "direction.nocturna.sw";
            case 6 -> "direction.nocturna.w";
            case 7 -> "direction.nocturna.nw";
            default -> "direction.nocturna.n";
        };
    }

    public static boolean isBuryableBlock(Block block) {
        if (block == null) {
            return false;
        }
        Identifier key = BuiltInRegistries.BLOCK.getKey(block);
        return key != null && "minecraft".equals(key.getNamespace()) && isBuryableBlockPath(key.getPath());
    }

    public static boolean isBuryableBlockPath(String path) {
        return path != null && BURYABLE_BLOCK_PATHS.contains(path);
    }

    private WerewolfUtilityRules() {}
}
