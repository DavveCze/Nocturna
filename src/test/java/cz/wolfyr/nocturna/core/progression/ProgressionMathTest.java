package cz.wolfyr.nocturna.core.progression;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgressionMathTest {

    @ParameterizedTest(name = "Total XP {0} should yield Level {1}")
    @CsvSource({
            "-50, 1",
            "0, 1",
            "149, 1",
            "150, 2",
            "399, 2",
            "400, 3",
            "749, 3",
            "750, 4",
            "1149, 4",
            "1150, 5",
            "1699, 5",
            "1700, 6",
            "2399, 6",
            "2400, 7",
            "3599, 7",
            "3600, 8",
            "5699, 8",
            "5700, 9",
            "8499, 9",
            "8500, 10",
            "100000, 10"
    })
    void testLevelCalculationFromXp(int xp, int expectedLevel) {
        assertEquals(expectedLevel, ProgressionMath.getLevelForTotalXp(xp));
    }

    @Test
    @DisplayName("Level points per level matches specification: L1=3, L2=2, L3-L6=3, L7-L9=4, L10=5")
    void testPointsPerLevelDistribution() {
        assertEquals(3, ProgressionMath.getSkillPointsForLevel(1));
        assertEquals(2, ProgressionMath.getSkillPointsForLevel(2));
        assertEquals(3, ProgressionMath.getSkillPointsForLevel(3));
        assertEquals(3, ProgressionMath.getSkillPointsForLevel(4));
        assertEquals(3, ProgressionMath.getSkillPointsForLevel(5));
        assertEquals(3, ProgressionMath.getSkillPointsForLevel(6));
        assertEquals(4, ProgressionMath.getSkillPointsForLevel(7));
        assertEquals(4, ProgressionMath.getSkillPointsForLevel(8));
        assertEquals(4, ProgressionMath.getSkillPointsForLevel(9));
        assertEquals(5, ProgressionMath.getSkillPointsForLevel(10));
    }

    @Test
    @DisplayName("Single level up from 1 to 2 gives 2 points")
    void testSingleLevelUpPoint() {
        assertEquals(2, ProgressionMath.calculateEarnedSkillPoints(1, 2));
    }

    @Test
    @DisplayName("Leveling up from 1 to 5 gives 2 + 3 + 3 + 3 = 11 points")
    void testMultipleLevelUpPoints() {
        assertEquals(11, ProgressionMath.calculateEarnedSkillPoints(1, 5));
    }

    @Test
    @DisplayName("Leveling up from 9 to 10 gives 5 points")
    void testMaxLevelBonusPoints() {
        assertEquals(5, ProgressionMath.calculateEarnedSkillPoints(9, 10));
    }

    @Test
    @DisplayName("Leveling up from level 1 to 10 yields exactly 31 points (L2:2 + L3-6:12 + L7-9:12 + L10:5)")
    void testFullProgressionTotalPoints() {
        // L2 (2) + L3(3) + L4(3) + L5(3) + L6(3) + L7(4) + L8(4) + L9(4) + L10(5) = 2 + 12 + 12 + 5 = 31
        assertEquals(31, ProgressionMath.calculateEarnedSkillPoints(1, 10));
    }

    @Test
    @DisplayName("No points awarded when level does not increase")
    void testNoLevelChangePoints() {
        assertEquals(0, ProgressionMath.calculateEarnedSkillPoints(5, 5));
        assertEquals(0, ProgressionMath.calculateEarnedSkillPoints(5, 4));
    }

    @Test
    @DisplayName("Required XP thresholds matches table")
    void testXpRequiredForLevel() {
        assertEquals(0, ProgressionMath.getXpRequiredForLevel(1));
        assertEquals(150, ProgressionMath.getXpRequiredForLevel(2));
        assertEquals(400, ProgressionMath.getXpRequiredForLevel(3));
        assertEquals(8500, ProgressionMath.getXpRequiredForLevel(10));
    }
}
