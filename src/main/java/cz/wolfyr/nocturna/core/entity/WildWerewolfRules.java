package cz.wolfyr.nocturna.core.entity;

import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Pure, testable rules for {@code nocturna:wild_werewolf}.
 */
public final class WildWerewolfRules {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 5;

    // Hard caps strictly below a maxed player Dire werewolf (44 HP, 13 DMG, 20 Armor, 1.0 HP/s regen)
    public static final double MAX_NPC_HEALTH = 75.0D;
    public static final double MAX_NPC_DIRE_DAMAGE = 11.5D;
    public static final double MAX_NPC_DIRE_ARMOR = 16.0D;
    public static final double MAX_NPC_REGEN_PER_SEC = 0.5D;

    public static final double DEFAULT_INFECTION_CHANCE = 0.35D;
    public static final double DEFAULT_BLEEDING_CHANCE = 0.25D;
    public static final double VILLAGE_REPLACEMENT_CHANCE = 0.07D;
    public static final double VILLAGE_EXCLUSION_RADIUS = 64.0D;
    public static final double PALE_BIOME_ALT_VARIANT_CHANCE = 0.20D;
    public static final double SPECIFIC_BIOME_PALE_CHANCE = 0.20D;

    private static final WerewolfVariant[] PALE_BIOME_ALT_VARIANTS = {
            WerewolfVariant.WOODS,
            WerewolfVariant.ASHEN,
            WerewolfVariant.BLACK,
            WerewolfVariant.CHESTNUT,
            WerewolfVariant.RUSTY
    };

    public record SpawnVariantSelection(WerewolfVariant variant, boolean paleToned) {}

    private WildWerewolfRules() {}

    public enum WerewolfVariant {
        PALE(0, 0xFFFFFF),
        WOODS(1, 0xD8C8B8),
        ASHEN(2, 0xB8C0C8),
        BLACK(3, 0x5A5D64),
        CHESTNUT(4, 0xA87A5C),
        RUSTY(5, 0xC87E52),
        SNOWY(6, 0xEEF4FA);

        private final int id;
        private final int tintRgb;

        WerewolfVariant(int id, int tintRgb) {
            this.id = id;
            this.tintRgb = tintRgb;
        }

        public int id() {
            return id;
        }

        public int tintRgb() {
            return tintRgb;
        }

        public static WerewolfVariant byId(int id) {
            for (WerewolfVariant variant : values()) {
                if (variant.id == id) {
                    return variant;
                }
            }
            return PALE;
        }

        public static WerewolfVariant fromBiomePath(String biomePath) {
            if (biomePath == null || biomePath.isEmpty()) {
                return PALE;
            }
            if (biomePath.contains("snowy") || biomePath.contains("frozen") || biomePath.contains("ice")) {
                return biomePath.contains("taiga") ? ASHEN : SNOWY;
            }
            if (biomePath.contains("old_growth") && biomePath.contains("taiga")) {
                return BLACK;
            }
            if (biomePath.contains("taiga")) {
                return CHESTNUT;
            }
            if (biomePath.contains("dark_forest") || biomePath.contains("forest")) {
                return WOODS;
            }
            if (biomePath.contains("savanna") || biomePath.contains("badlands") || biomePath.contains("winds")) {
                return RUSTY;
            }
            return PALE;
        }
    }

    /**
     * Selects a spawn variant for the given biome path.
     * <ul>
     *   <li>In {@link WerewolfVariant#PALE} biomes, there is a {@link #PALE_BIOME_ALT_VARIANT_CHANCE} (20%)
     *       chance to spawn as a pale-toned version of another natural variant.</li>
     *   <li>In biome-specific biomes, there is a {@link #SPECIFIC_BIOME_PALE_CHANCE} (20%)
     *       chance to spawn as a {@code PALE}-based werewolf mildly toned towards that biome's variant.</li>
     * </ul>
     */
    public static SpawnVariantSelection selectSpawnVariant(
            String biomePath,
            double altChanceRoll,
            double altVariantRoll
    ) {
        WerewolfVariant base = WerewolfVariant.fromBiomePath(biomePath);
        if (base != WerewolfVariant.PALE) {
            if (altChanceRoll >= 0.0D && altChanceRoll < SPECIFIC_BIOME_PALE_CHANCE) {
                return new SpawnVariantSelection(base, true);
            }
            return new SpawnVariantSelection(base, false);
        }
        if (altChanceRoll >= 0.0D && altChanceRoll < PALE_BIOME_ALT_VARIANT_CHANCE) {
            double clamped = Double.isNaN(altVariantRoll) ? 0.0D : Math.clamp(altVariantRoll, 0.0D, 0.999999D);
            int idx = Math.clamp((int) Math.floor(clamped * PALE_BIOME_ALT_VARIANTS.length), 0, PALE_BIOME_ALT_VARIANTS.length - 1);
            return new SpawnVariantSelection(PALE_BIOME_ALT_VARIANTS[idx], true);
        }
        return new SpawnVariantSelection(WerewolfVariant.PALE, false);
    }

    /**
     * Determines whether the wild werewolf should be in Dire Form.
     *
     * @param isOverworld       whether the entity is in the Overworld
     * @param dayTime           world day time (0..24000+)
     * @param moonPhase         vanilla moon phase (0 = full moon)
     * @param provokedBySilver  whether recently hit by a silver weapon
     * @param hasRecentTarget   whether the entity currently has an active/recent combat target
     * @return {@code true} if it should be in Dire Form
     */
    public static boolean shouldBeDireForm(
            boolean isOverworld,
            long dayTime,
            int moonPhase,
            boolean provokedBySilver,
            boolean hasRecentTarget
    ) {
        if (provokedBySilver || hasRecentTarget) {
            return true;
        }
        if (!isOverworld) {
            return false;
        }
        long timeOfDay = Math.floorMod(dayTime, 24000L);
        boolean isNight = timeOfDay >= 13000L && timeOfDay < 23000L;
        boolean isFullMoon = moonPhase == 0;
        return isNight && isFullMoon;
    }

    /**
     * Resolves the Dire Form state during a server tick.
     * Dead or dying entities preserve their last form until standard removal.
     */
    public static boolean resolveTickDireForm(
            boolean isAlive,
            boolean isDeadOrDying,
            boolean currentDireForm,
            boolean isOverworld,
            long dayTime,
            int moonPhase,
            boolean provokedBySilver,
            boolean hasRecentTarget
    ) {
        if (!isAlive || isDeadOrDying) {
            return currentDireForm;
        }
        return shouldBeDireForm(isOverworld, dayTime, moonPhase, provokedBySilver, hasRecentTarget);
    }

    /**
     * Checks whether a Dire Form bite can infect the target with {@code nocturna:wolf_gift}.
     */
    public static float clampLoadedHealth(float savedHealth, double maxHealth) {
        if (maxHealth <= 0.0D) {
            return 0.0F;
        }
        if (savedHealth <= 0.0F) {
            return 0.0F;
        }
        return (float) Math.min(savedHealth, maxHealth);
    }

    public static boolean canInfectTarget(
            boolean isDireForm,
            boolean targetIsWerewolf,
            boolean targetHasWolfGift,
            double roll
    ) {
        if (!isDireForm || targetIsWerewolf || targetHasWolfGift) {
            return false;
        }
        return roll >= 0.0D && roll < DEFAULT_INFECTION_CHANCE;
    }

    /**
     * Checks whether a newly spawned villager in a village can be replaced by a wild werewolf.
     */
    public static boolean canReplaceVillageSpawn(
            boolean inVillageStructure,
            boolean hasCustomName,
            boolean hasTrades,
            boolean nearbyWerewolfExists,
            double roll
    ) {
        if (!inVillageStructure || hasCustomName || hasTrades || nearbyWerewolfExists) {
            return false;
        }
        return roll >= 0.0D && roll < VILLAGE_REPLACEMENT_CHANCE;
    }

    public static int clampLevel(int level) {
        return Math.clamp(level, MIN_LEVEL, MAX_LEVEL);
    }

    /**
     * Weighted spawn level roll: Lv1 35%, Lv2 30%, Lv3 20%, Lv4 10%, Lv5 5%.
     */
    public static int rollSpawnLevel(double roll) {
        if (roll < 0.35D) return 1;
        if (roll < 0.65D) return 2;
        if (roll < 0.85D) return 3;
        if (roll < 0.95D) return 4;
        return 5;
    }

    public static float visualScaleForLevel(int level) {
        int clamped = clampLevel(level);
        return 0.94F + (clamped - 1) * 0.04F; // 0.94 -> 0.98 -> 1.02 -> 1.06 -> 1.10
    }

    /**
     * Rolls a random subset of werewolf skill-tree abilities appropriate for the NPC's level.
     * Player ultimates are excluded so NPCs never surpass a maxed player.
     */
    public static Set<Identifier> rollRandomSkills(int level, Random random) {
        int clamped = clampLevel(level);
        List<Identifier> pool = new ArrayList<>();
        pool.add(WerewolfSkills.STRENGTH_1);
        pool.add(WerewolfSkills.FASTER_REGENERATION);
        if (clamped >= 2) {
            pool.add(WerewolfSkills.ARMOR_1);
            pool.add(WerewolfSkills.SURVIVAL_INSTINCT);
        }
        if (clamped >= 3) {
            pool.add(WerewolfSkills.STRENGTH_2);
            pool.add(WerewolfSkills.BLEEDING);
            pool.add(WerewolfSkills.RENDING_SLASHES);
        }
        if (clamped >= 4) {
            pool.add(WerewolfSkills.ARMOR_2);
            pool.add(WerewolfSkills.BLOODLUST);
        }
        Collections.shuffle(pool, random);

        int count = Math.min(pool.size(), switch (clamped) {
            case 1 -> random.nextInt(2);      // 0-1
            case 2 -> 1 + random.nextInt(2);  // 1-2
            case 3 -> 2 + random.nextInt(2);  // 2-3
            case 4 -> 3 + random.nextInt(2);  // 3-4
            default -> 4 + random.nextInt(2); // 4-5
        });

        return Set.copyOf(new LinkedHashSet<>(pool.subList(0, count)));
    }

    public record NpcCombatStats(
            double maxHealth,
            double direDamage,
            double direArmor,
            double regenPerSecond,
            double bleedingChance
    ) {}

    /**
     * Computes level- and skill-scaled combat stats, capped strictly below a maxed player Dire werewolf.
     */
    public static NpcCombatStats computeCombatStats(int level, Set<Identifier> skills) {
        int clamped = clampLevel(level);
        double hp = 40.0D + (clamped - 1) * 7.5D; // 40, 47.5, 55, 62.5, 70
        double dmg = 7.0D + (clamped - 1) * 0.9D; // 7.0 .. 10.6
        double armor = 4.0D + (clamped - 1) * 2.5D; // 4.0 .. 14.0
        double regen = 0.0D;
        double bleedChance = DEFAULT_BLEEDING_CHANCE;

        if (skills.contains(WerewolfSkills.STRENGTH_1)) dmg += 0.5D;
        if (skills.contains(WerewolfSkills.STRENGTH_2)) dmg += 0.8D;
        if (skills.contains(WerewolfSkills.RENDING_SLASHES)) dmg += 0.6D;
        if (skills.contains(WerewolfSkills.ARMOR_1)) armor += 2.0D;
        if (skills.contains(WerewolfSkills.ARMOR_2)) armor += 2.5D;
        if (skills.contains(WerewolfSkills.SURVIVAL_INSTINCT)) hp += 2.0D;
        if (skills.contains(WerewolfSkills.FASTER_REGENERATION)) regen += 0.5D;
        if (skills.contains(WerewolfSkills.BLEEDING)) bleedChance = 0.50D;

        return new NpcCombatStats(
                Math.min(hp, MAX_NPC_HEALTH),
                Math.min(dmg, MAX_NPC_DIRE_DAMAGE),
                Math.min(armor, MAX_NPC_DIRE_ARMOR),
                Math.min(regen, MAX_NPC_REGEN_PER_SEC),
                bleedChance
        );
    }
}
