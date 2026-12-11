package cz.wolfyr.nocturna.core.progression;

public final class ProgressionMath {
    public static final int LEVEL_CAP = 10;

    /**
     * Cumulative XP thresholds required to reach levels 2 through 10.
     * Index 0 = Level 2 (150 XP), Index 8 = Level 10 (8500 XP).
     */
    public static final int[] XP_THRESHOLDS = new int[]{
            150, 400, 750, 1150, 1700, 2400, 3600, 5700, 8500
    };

    /**
     * Skill points awarded upon reaching each specific level.
     * Level 1 = 3 (innate/starting), Level 2 = 2, Levels 3-6 = 3, Levels 7-9 = 4, Level 10 = 5.
     */
    public static int getSkillPointsForLevel(int level) {
        return switch (level) {
            case 1 -> 3;
            case 2 -> 2;
            case 3, 4, 5, 6 -> 3;
            case 7, 8, 9 -> 4;
            case 10 -> 5;
            default -> 0;
        };
    }

    /**
     * Calculates the player level (1..10) based on cumulative experience.
     */
    public static int getLevelForTotalXp(int totalXp) {
        if (totalXp < 0) {
            return 1;
        }
        int level = 1;
        for (int i = 0; i < XP_THRESHOLDS.length; i++) {
            if (totalXp >= XP_THRESHOLDS[i]) {
                level = i + 2;
            } else {
                break;
            }
        }
        return Math.min(level, LEVEL_CAP);
    }

    /**
     * Calculates the cumulative XP required to reach a given target level (1..10).
     */
    public static int getXpRequiredForLevel(int targetLevel) {
        if (targetLevel <= 1) {
            return 0;
        }
        int index = Math.min(targetLevel, LEVEL_CAP) - 2;
        return XP_THRESHOLDS[index];
    }

    /**
     * Calculates skill points earned when advancing from oldLevel to newLevel.
     * Rules: L2=2, L3-L6=3, L7-L9=4, L10=5.
     */
    public static int calculateEarnedSkillPoints(int oldLevel, int newLevel) {
        if (newLevel <= oldLevel) {
            return 0;
        }
        int points = 0;
        for (int lvl = oldLevel + 1; lvl <= Math.min(newLevel, LEVEL_CAP); lvl++) {
            points += getSkillPointsForLevel(lvl);
        }
        return points;
    }

    public static int calculateKillXp(
            cz.wolfyr.nocturna.core.attachment.PlayerTransformation trans,
            boolean isHostileMonster,
            boolean isFullMoonNight,
            boolean hasBloodpact,
            boolean isLycanthropeVictim
    ) {
        if (!isHostileMonster || trans == null) {
            return 0;
        }
        if (trans.isArchetype(cz.wolfyr.nocturna.core.util.NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            if (trans.isHuman()) {
                return 0;
            }
            int xp = cz.wolfyr.nocturna.core.transformation.TransformationRules.calculateFullMoonXp(10, true, isFullMoonNight);
            if (hasBloodpact && isLycanthropeVictim) {
                xp = Math.round(xp * 1.5F);
            }
            return xp;
        }
        if (trans.isArchetype(cz.wolfyr.nocturna.core.util.NocturnaConstants.ARCHETYPE_HUNTER)) {
            return 10;
        }
        return 0;
    }

    private ProgressionMath() {}
}
