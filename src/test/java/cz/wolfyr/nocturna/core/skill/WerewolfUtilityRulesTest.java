package cz.wolfyr.nocturna.core.skill;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WerewolfUtilityRulesTest {

    @Test
    void trackingRangeScalesWithLevel() {
        assertEquals(54, WerewolfUtilityRules.calculateTrackingRange(1));
        assertEquals(108, WerewolfUtilityRules.calculateTrackingRange(10));
        assertEquals(54, WerewolfUtilityRules.calculateTrackingRange(0));
    }

    @Test
    void cardinalDirectionsMapCorrectly() {
        assertEquals("direction.nocturna.n", WerewolfUtilityRules.getCardinalDirectionKey(0, -10));
        assertEquals("direction.nocturna.ne", WerewolfUtilityRules.getCardinalDirectionKey(10, -10));
        assertEquals("direction.nocturna.e", WerewolfUtilityRules.getCardinalDirectionKey(10, 0));
        assertEquals("direction.nocturna.se", WerewolfUtilityRules.getCardinalDirectionKey(10, 10));
        assertEquals("direction.nocturna.s", WerewolfUtilityRules.getCardinalDirectionKey(0, 10));
        assertEquals("direction.nocturna.sw", WerewolfUtilityRules.getCardinalDirectionKey(-10, 10));
        assertEquals("direction.nocturna.w", WerewolfUtilityRules.getCardinalDirectionKey(-10, 0));
        assertEquals("direction.nocturna.nw", WerewolfUtilityRules.getCardinalDirectionKey(-10, -10));
    }

    @Test
    void buryableBlockPathsAllowNaturalSoilAndRejectStone() {
        assertTrue(WerewolfUtilityRules.isBuryableBlockPath("dirt"));
        assertTrue(WerewolfUtilityRules.isBuryableBlockPath("grass_block"));
        assertTrue(WerewolfUtilityRules.isBuryableBlockPath("sand"));
        assertTrue(WerewolfUtilityRules.isBuryableBlockPath("gravel"));
        assertFalse(WerewolfUtilityRules.isBuryableBlockPath("stone"));
        assertFalse(WerewolfUtilityRules.isBuryableBlockPath("oak_planks"));
    }

    @Test
    void buryAndTrackingAreCyclableActiveAbilities() {
        Set<Identifier> unlocked = Set.of(WerewolfSkills.BURY, WerewolfSkills.TRACKING);
        Optional<Identifier> first = WerewolfAbilityRules.cycleSelectedActiveAbility(Optional.empty(), unlocked);
        assertEquals(Optional.of(WerewolfSkills.BURY), first);

        Optional<Identifier> second = WerewolfAbilityRules.cycleSelectedActiveAbility(first, unlocked);
        assertEquals(Optional.of(WerewolfSkills.TRACKING), second);

        Optional<Identifier> wrapped = WerewolfAbilityRules.cycleSelectedActiveAbility(second, unlocked);
        assertEquals(Optional.of(WerewolfSkills.BURY), wrapped);
    }
}
