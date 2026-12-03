package cz.wolfyr.nocturna;

import cz.wolfyr.nocturna.client.renderer.DireFormAnimatable;
import cz.wolfyr.nocturna.client.renderer.DireFormRenderer;
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Phase21BWerewolfPolishTest {

    @Test
    @DisplayName("deathRotationDegrees starts at 0, progresses monotonically, clamps at 90, and never returns NaN")
    void testDeathRotationDegrees() {
        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(0.0F), 1e-6F);
        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(-5.0F), 1e-6F);
        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(0.5F), 1e-6F);
        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(1.0F), 1e-6F);

        float prev = 0.0F;
        for (float t = 1.5F; t <= 20.0F; t += 0.5F) {
            float deg = DireFormRenderer.deathRotationDegrees(t);
            assertTrue(Float.isFinite(deg), "Rotation must be finite for deathTime=" + t);
            assertTrue(deg >= prev, "Rotation must be monotonically non-decreasing at deathTime=" + t);
            assertTrue(deg <= 90.0F, "Rotation must not exceed 90 degrees at deathTime=" + t);
            prev = deg;
        }

        assertEquals(90.0F, DireFormRenderer.deathRotationDegrees(13.5F), 1e-4F);
        assertEquals(90.0F, DireFormRenderer.deathRotationDegrees(20.0F), 1e-4F);
        assertEquals(90.0F, DireFormRenderer.deathRotationDegrees(100.0F), 1e-4F);

        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(Float.NaN), 1e-6F);
        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(Float.POSITIVE_INFINITY), 1e-6F);
        assertEquals(0.0F, DireFormRenderer.deathRotationDegrees(Float.NEGATIVE_INFINITY), 1e-6F);
    }

    @Test
    @DisplayName("isDeadState only activates for finite positive deathTime")
    void testIsDeadState() {
        assertFalse(DireFormRenderer.isDeadState(0.0F));
        assertFalse(DireFormRenderer.isDeadState(-1.0F));
        assertFalse(DireFormRenderer.isDeadState(Float.NaN));
        assertFalse(DireFormRenderer.isDeadState(Float.POSITIVE_INFINITY));
        assertTrue(DireFormRenderer.isDeadState(1.0F));
        assertTrue(DireFormRenderer.isDeadState(10.25F));
    }

    @Test
    @DisplayName("packedOverlayFor returns NO_OVERLAY when unhurt and standard red overlay when hurt/dying")
    void testPackedOverlayFor() {
        assertEquals(OverlayTexture.NO_OVERLAY, DireFormRenderer.packedOverlayFor(false));
        int hurtOverlay = DireFormRenderer.packedOverlayFor(true);
        assertNotEquals(OverlayTexture.NO_OVERLAY, hurtOverlay);
        assertEquals(OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(true)), hurtOverlay);
    }

    @Test
    @DisplayName("Death state takes priority over movement, sprint, crouch, aware, howl, and attack animations")
    void testDeathAnimationPriority() {
        assertNull(DireFormAnimatable.resolveMovementAnimation(true, true, true, true, true));
        assertNull(DireFormAnimatable.resolveMovementAnimation(true, false, false, true, false));
        assertNull(DireFormAnimatable.resolveMovementAnimation(true, false, false, false, true));
        assertNull(DireFormAnimatable.resolveHowlAnimation(true, true));
        assertNull(DireFormAnimatable.resolveAttackAnimation(true, true, false));
        assertNull(DireFormAnimatable.resolveAttackAnimation(true, true, true));

        assertEquals(DireFormAnimatable.WALK_ANIM,
                DireFormAnimatable.resolveMovementAnimation(false, false, false, true, false));
        assertEquals(DireFormAnimatable.RUN_ANIM,
                DireFormAnimatable.resolveMovementAnimation(false, false, true, true, false));
        assertEquals(DireFormAnimatable.SNEAK_WALK_ANIM,
                DireFormAnimatable.resolveMovementAnimation(false, true, false, true, false));
        assertEquals(DireFormAnimatable.AWARE_ANIM,
                DireFormAnimatable.resolveMovementAnimation(false, false, false, false, true));
        assertEquals(DireFormAnimatable.HOWL_ANIM,
                DireFormAnimatable.resolveHowlAnimation(false, true));
        assertEquals(DireFormAnimatable.ATTACK_PAW_ANIM,
                DireFormAnimatable.resolveAttackAnimation(false, true, false));
        assertEquals(DireFormAnimatable.ATTACK_BITE_ANIM,
                DireFormAnimatable.resolveAttackAnimation(false, true, true));
    }

    @Test
    @DisplayName("Dying or dead WildWerewolfEntity preserves its last form during server tick")
    void testDeadOrDyingPreservesLastForm() {
        // Dying in Dire Form during daytime without provocation/target must keep Dire Form
        assertTrue(WildWerewolfRules.resolveTickDireForm(false, true, true, true, 6000L, 4, false, false));
        assertTrue(WildWerewolfRules.resolveTickDireForm(true, true, true, true, 6000L, 4, false, false));
        assertTrue(WildWerewolfRules.resolveTickDireForm(false, false, true, true, 6000L, 4, false, false));

        // Dying in Human Form during full moon night must keep Human Form
        assertFalse(WildWerewolfRules.resolveTickDireForm(false, true, false, true, 18000L, 0, false, false));
        assertFalse(WildWerewolfRules.resolveTickDireForm(true, true, false, true, 18000L, 0, false, false));
        assertFalse(WildWerewolfRules.resolveTickDireForm(false, false, false, true, 18000L, 0, false, false));

        // Living entity still switches normally
        assertFalse(WildWerewolfRules.resolveTickDireForm(true, false, true, true, 6000L, 4, false, false));
        assertTrue(WildWerewolfRules.resolveTickDireForm(true, false, false, true, 18000L, 0, false, false));
    }
}
