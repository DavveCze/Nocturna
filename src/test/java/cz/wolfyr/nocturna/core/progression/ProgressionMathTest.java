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
    @DisplayName("Single level up from 1 to 2 gives 1 point")
    void testSingleLevelUpPoint() {
        assertEquals(1, ProgressionMath.calculateEarnedSkillPoints(1, 2));
    }

    @Test
    @DisplayName("Leveling up from 1 to 5 gives 4 points (1 per level)")
    void testMultipleLevelUpPoints() {
        assertEquals(4, ProgressionMath.calculateEarnedSkillPoints(1, 5));
    }

    @Test
    @DisplayName("Leveling up from 9 to 10 gives 3 points bonus")
    void testMaxLevelBonusPoints() {
        assertEquals(3, ProgressionMath.calculateEarnedSkillPoints(9, 10));
    }

    @Test
    @DisplayName("Full progression from level 1 to 10 yields exactly 11 points (8 + 3)")
    void testFullProgressionTotalPoints() {
        assertEquals(11, ProgressionMath.calculateEarnedSkillPoints(1, 10));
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
