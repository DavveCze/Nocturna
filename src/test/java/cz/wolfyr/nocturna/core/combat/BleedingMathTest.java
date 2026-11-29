package cz.wolfyr.nocturna.core.combat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BleedingMathTest {

    @Test
    @DisplayName("Depth clamping restricts values strictly to 1..4")
    void testClampDepth() {
        assertEquals(1, BleedingMath.clampDepth(-10));
        assertEquals(1, BleedingMath.clampDepth(0));
        assertEquals(1, BleedingMath.clampDepth(1));
        assertEquals(2, BleedingMath.clampDepth(2));
        assertEquals(3, BleedingMath.clampDepth(3));
        assertEquals(4, BleedingMath.clampDepth(4));
        assertEquals(4, BleedingMath.clampDepth(5));
        assertEquals(4, BleedingMath.clampDepth(100));
    }

    @Test
    @DisplayName("Repeated application increments wound depth up to ceiling 4")
    void testNextDepthCeiling() {
        assertEquals(2, BleedingMath.nextDepth(1));
        assertEquals(3, BleedingMath.nextDepth(2));
        assertEquals(4, BleedingMath.nextDepth(3));
        assertEquals(4, BleedingMath.nextDepth(4), "Depth must not exceed maximum cap 4");
        assertEquals(4, BleedingMath.nextDepth(5), "Over-cap input should stay at 4");
    }

    @Test
    @DisplayName("Repeated application increments MobEffect amplifier up to ceiling 3")
    void testNextAmplifierCeiling() {
        assertEquals(1, BleedingMath.nextAmplifier(0));
        assertEquals(2, BleedingMath.nextAmplifier(1));
        assertEquals(3, BleedingMath.nextAmplifier(2));
        assertEquals(3, BleedingMath.nextAmplifier(3), "Amplifier must not exceed cap 3 (Bleeding IV)");
    }

    @Test
    @DisplayName("Conversion between amplifier and wound depth is consistent")
    void testAmplifierDepthConversion() {
        for (int amp = 0; amp <= 3; amp++) {
            int depth = BleedingMath.amplifierToDepth(amp);
            assertEquals(amp + 1, depth);
            assertEquals(amp, BleedingMath.depthToAmplifier(depth));
        }
    }

    @Test
    @DisplayName("Damage tick interval decreases with higher wound depth")
    void testTickIntervalScaling() {
        assertEquals(120, BleedingMath.getTickInterval(1), "Depth 1 damages every 6.0s (120 ticks)");
        assertEquals(60, BleedingMath.getTickInterval(2), "Depth 2 damages every 3.0s (60 ticks)");
        assertEquals(30, BleedingMath.getTickInterval(3), "Depth 3 damages every 1.5s (30 ticks)");
        assertEquals(15, BleedingMath.getTickInterval(4), "Depth 4 damages every 0.75s (15 ticks)");
    }

    @Test
    @DisplayName("Duration increases with higher wound depth")
    void testDurationScaling() {
        assertEquals(200, BleedingMath.getDurationTicks(1), "Depth 1 duration is 10s (200 ticks)");
        assertEquals(300, BleedingMath.getDurationTicks(2), "Depth 2 duration is 15s (300 ticks)");
        assertEquals(400, BleedingMath.getDurationTicks(3), "Depth 3 duration is 20s (400 ticks)");
        assertEquals(500, BleedingMath.getDurationTicks(4), "Depth 4 duration is 25s (500 ticks)");
    }

    @Test
    @DisplayName("isTickReady triggers only at exact interval multiples")
    void testIsTickReady() {
        // For depth 3 (interval = 30 ticks)
        assertTrue(BleedingMath.isTickReady(0, 3));
        assertFalse(BleedingMath.isTickReady(15, 3));
        assertTrue(BleedingMath.isTickReady(30, 3));
        assertTrue(BleedingMath.isTickReady(60, 3));
        assertFalse(BleedingMath.isTickReady(61, 3));
    }

    @Test
    @DisplayName("Deepen chance diminishes with higher wound depth")
    void testDeepenChanceScaling() {
        assertEquals(1.0F, BleedingMath.getDeepenChance(1), 0.001F);
        assertEquals(0.5F, BleedingMath.getDeepenChance(2), 0.001F);
        assertEquals(1.0F / 3.0F, BleedingMath.getDeepenChance(3), 0.001F);
        assertEquals(0.25F, BleedingMath.getDeepenChance(4), 0.001F);
    }
}
