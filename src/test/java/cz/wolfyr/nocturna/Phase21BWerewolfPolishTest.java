package cz.wolfyr.nocturna;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.GeoRenderState;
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

    @Test
    @DisplayName("DireForm attack state persists for full duration, ignores mid-swing spam re-triggers, and allows re-trigger after completion")
    void testAttackDurationAndRetrigger() {
        final int entityId = 9001;
        DireFormRenderer.clearEntityState(entityId);
        try {
            // Standing paw swipe: 11 ticks (0.52s)
            DireFormRenderer.AttackSnapshot start = DireFormRenderer.updateAttackState(entityId, false, 0.2F, false);
            assertTrue(start.active());
            assertFalse(start.bite());
            assertEquals(1, start.triggerSeq());

            // Simulate Vanilla swing active for 5 more ticks (total 6 ticks)
            for (int t = 1; t <= 5; t++) {
                DireFormRenderer.tickActiveAttacks();
                DireFormRenderer.AttackSnapshot snap = DireFormRenderer.updateAttackState(entityId, false, 0.2F + t * 0.15F, false);
                assertTrue(snap.active());
                assertEquals(1, snap.triggerSeq(), "Same swing must not increment trigger sequence");
            }

            // Vanilla swing drops to 0.0F at tick 6, but attack_paw (11 ticks) must stay active for ticks 6..10
            for (int t = 6; t < DireFormAnimatable.ATTACK_PAW_DURATION_TICKS; t++) {
                DireFormRenderer.tickActiveAttacks();
                DireFormRenderer.AttackSnapshot snap = DireFormRenderer.updateAttackState(entityId, false, 0.0F, false);
                assertTrue(snap.active(), "Attack must stay active at tick " + t + " after swing flag ends");
            }

            // After 11th tick, attack finishes
            DireFormRenderer.tickActiveAttacks();
            DireFormRenderer.AttackSnapshot finished = DireFormRenderer.updateAttackState(entityId, false, 0.0F, false);
            assertFalse(finished.active());

            // Spam-clicking while crouching (attack_bite: 10 ticks) must not restart mid-animation
            DireFormRenderer.AttackSnapshot biteStart = DireFormRenderer.updateAttackState(entityId, false, 0.15F, true);
            assertTrue(biteStart.active());
            assertTrue(biteStart.bite());
            assertEquals(1, biteStart.triggerSeq());

            DireFormRenderer.tickActiveAttacks();
            DireFormRenderer.tickActiveAttacks();
            // Spam swing while previous is still running (attackTime drops from 0.45F -> 0.10F)
            DireFormRenderer.updateAttackState(entityId, false, 0.45F, true);
            DireFormRenderer.AttackSnapshot spamIgnored = DireFormRenderer.updateAttackState(entityId, false, 0.10F, true);
            assertTrue(spamIgnored.active());
            assertEquals(1, spamIgnored.triggerSeq(), "Spam click during active attack must not restart animation");

            // Original 10 ticks finish after 8 more ticks (2 + 8 = 10), not reset to 10
            for (int t = 2; t < DireFormAnimatable.ATTACK_BITE_DURATION_TICKS - 1; t++) {
                DireFormRenderer.tickActiveAttacks();
                assertTrue(DireFormRenderer.updateAttackState(entityId, false, 0.0F, true).active());
            }
            DireFormRenderer.tickActiveAttacks();
            assertFalse(DireFormRenderer.updateAttackState(entityId, false, 0.0F, true).active());

            // New click after completion triggers cleanly
            DireFormRenderer.AttackSnapshot nextBite = DireFormRenderer.updateAttackState(entityId, false, 0.15F, true);
            assertTrue(nextBite.active());
            assertEquals(1, nextBite.triggerSeq());
        } finally {
            DireFormRenderer.clearEntityState(entityId);
        }
    }

    @Test
    @DisplayName("Dire Form attack speed modifier limits vanilla 4.0 hand speed to ~1.9 attacks/sec")
    void testDireFormAttackSpeedConstant() {
        double effectiveSpeed = 4.0D + cz.wolfyr.nocturna.core.util.NocturnaConstants.DIRE_FORM_ATTACK_SPEED_MODIFIER;
        assertEquals(1.9D, effectiveSpeed, 1e-6D);
    }

    @Test
    @DisplayName("DireFormAnimatable layers crouch movement (sneak/sneak_walk) with attack_bite simultaneously and uses fast attack transition")
    @SuppressWarnings("unchecked")
    void testCrouchAndAttackLayering() {
        DireFormAnimatable animatable = new DireFormAnimatable();
        AnimatableManager<DireFormAnimatable> manager = animatable.getAnimatableInstanceCache().getManagerForId(42L);
        AnimationController<DireFormAnimatable> movement =
                (AnimationController<DireFormAnimatable>) manager.getAnimationControllers().get("movement");
        AnimationController<DireFormAnimatable> attack =
                (AnimationController<DireFormAnimatable>) manager.getAnimationControllers().get("attack");

        assertTrue(attack.getTransitionTicks() <= 2, "Attack controller transitionTicks must be <= 2 for immediate wind-up");

        GeoRenderState.Impl renderState = new GeoRenderState.Impl();
        renderState.addGeckolibData(DireFormRenderer.IS_DEAD, false);
        renderState.addGeckolibData(DataTickets.IS_CROUCHING, true);
        renderState.addGeckolibData(DataTickets.SPRINTING, false);
        renderState.addGeckolibData(DataTickets.IS_MOVING, false);
        renderState.addGeckolibData(DireFormRenderer.IS_AWARE, false);
        renderState.addGeckolibData(DataTickets.SWINGING_ARM, true);
        renderState.addGeckolibData(DireFormRenderer.ATTACK_IS_BITE, true);
        renderState.addGeckolibData(DireFormRenderer.ATTACK_TRIGGER_SEQ, 1);

        // Stationary crouch + bite
        assertEquals(PlayState.CONTINUE, animatable.handleMovementState(new AnimationTest<>(animatable, renderState, manager, movement)));
        assertEquals(DireFormAnimatable.SNEAK_ANIM, movement.getCurrentRawAnimation());
        assertEquals(PlayState.CONTINUE, animatable.handleAttackState(new AnimationTest<>(animatable, renderState, manager, attack)));
        assertEquals(DireFormAnimatable.ATTACK_BITE_ANIM, attack.getCurrentRawAnimation());

        // Moving crouch + bite
        renderState.addGeckolibData(DataTickets.IS_MOVING, true);
        assertEquals(PlayState.CONTINUE, animatable.handleMovementState(new AnimationTest<>(animatable, renderState, manager, movement)));
        assertEquals(DireFormAnimatable.SNEAK_WALK_ANIM, movement.getCurrentRawAnimation());
        assertEquals(PlayState.CONTINUE, animatable.handleAttackState(new AnimationTest<>(animatable, renderState, manager, attack)));
        assertEquals(DireFormAnimatable.ATTACK_BITE_ANIM, attack.getCurrentRawAnimation());

        // Re-triggering attack resets controller cleanly while keeping ATTACK_BITE_ANIM
        renderState.addGeckolibData(DireFormRenderer.ATTACK_TRIGGER_SEQ, 2);
        assertEquals(PlayState.CONTINUE, animatable.handleAttackState(new AnimationTest<>(animatable, renderState, manager, attack)));
        assertEquals(DireFormAnimatable.ATTACK_BITE_ANIM, attack.getCurrentRawAnimation());

        // Ending attack stops attack layer without stopping crouch movement layer
        renderState.addGeckolibData(DataTickets.SWINGING_ARM, false);
        assertEquals(PlayState.STOP, animatable.handleAttackState(new AnimationTest<>(animatable, renderState, manager, attack)));
        assertEquals(PlayState.CONTINUE, animatable.handleMovementState(new AnimationTest<>(animatable, renderState, manager, movement)));
        assertEquals(DireFormAnimatable.SNEAK_WALK_ANIM, movement.getCurrentRawAnimation());
    }
}
