package cz.wolfyr.nocturna.client.renderer;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.instance.SingletonAnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.EasingType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.constant.DataTickets;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * GeckoLib 5 GeoAnimatable for Werewolf Dire Form.
 *
 * <p>Animation layer architecture (bottom → top):
 * <ol>
 *   <li><b>movement</b> – locomotion (idle/walk/run/sneak/sneak_walk/aware).
 *       transitionTicks=5, EASE_OUT_QUAD smooths large body/head displacements
 *       (walk head y=-3, run/sneak head y=-13) so they ease in rather than snap.</li>
 *   <li><b>howl</b> – dedicated controller for the howl one-shot so it doesn't
 *       fight with locomotion state and gets its own 8-tick ease-in transition.</li>
 *   <li><b>attack</b> – layered attack animations with 5-tick transition to avoid
 *       jarring snap when idle's math.sin arm expressions are mid-wave.</li>
 * </ol>
 *
 * <p>Uses a singleton cache mapping player entity IDs to independent animation
 * states, so each player's anim_time/controller state is fully independent.
 */
public class DireFormAnimatable implements GeoAnimatable {
    public static final DireFormAnimatable INSTANCE = new DireFormAnimatable();
    /** Isolated animatable instance for 3D GUI previews so preview animations never leak to world entities. */
    public static final DireFormAnimatable PREVIEW_INSTANCE = new DireFormAnimatable();

    public static final RawAnimation IDLE_ANIM       = RawAnimation.begin().thenLoop("animation.werewolf_beast.idle");
    public static final RawAnimation WALK_ANIM       = RawAnimation.begin().thenLoop("animation.werewolf_beast.walk");
    public static final RawAnimation RUN_ANIM        = RawAnimation.begin().thenLoop("animation.werewolf_beast.run");
    public static final RawAnimation SNEAK_ANIM      = RawAnimation.begin().thenLoop("animation.werewolf_beast.sneak");
    public static final RawAnimation SNEAK_WALK_ANIM = RawAnimation.begin().thenLoop("animation.werewolf_beast.sneak_walk");
    public static final RawAnimation AWARE_ANIM      = RawAnimation.begin().thenPlay("animation.werewolf_beast.aware");
    public static final RawAnimation HOWL_ANIM       = RawAnimation.begin().thenPlay("animation.werewolf_beast.howl");
    public static final RawAnimation ATTACK_PAW_ANIM  = RawAnimation.begin().thenPlay("animation.werewolf_beast.attack_paw");
    public static final RawAnimation ATTACK_BITE_ANIM = RawAnimation.begin().thenPlay("animation.werewolf_beast.attack_bite");

    /** Active GeckoLib animation durations in ticks (20 TPS): attack_paw=0.52s (11t), attack_bite=0.50s (10t). */
    public static final int ATTACK_PAW_DURATION_TICKS = 11;
    public static final int ATTACK_BITE_DURATION_TICKS = 10;

    private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
    private final Map<AnimationController<?>, Integer> lastAttackTriggerSeq =
            Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // ── Layer 1: Locomotion ──────────────────────────────────────────────────
        // 5 transition ticks (~0.7 s) + EASE_OUT_QUAD:
        //   • Absorbs the large head displacement between idle (y=0) and
        //     walk (y=-3), or walk/idle and run/sneak (y=-13, z=-17, rotX=48/50).
        //   • Smooths the math.sin arm oscillations of idle when switching to
        //     walk/run/sneak which have keyframe-based arm poses.
        controllers.add(
            new AnimationController<DireFormAnimatable>("movement", 5, this::handleMovementState)
            .setOverrideEasingType(EasingType.EASE_OUT_QUAD)
        );

        // ── Layer 2: Howl (dedicated controller) ────────────────────────────────
        // Howl is a one-shot that plays over the locomotion pose.  Keeping it in a
        // separate controller with its own 8-tick ease prevents it from disrupting
        // the locomotion controller's timeline and avoids the 1-2 s delay that
        // occurred when howl was embedded inside the movement switch (the controller
        // would restart its own transition every time the state handler re-evaluated
        // but returned a *different* animation than the previous frame).
        controllers.add(
            new AnimationController<DireFormAnimatable>("howl", 8, state -> {
                RawAnimation anim = resolveHowlAnimation(
                        Boolean.TRUE.equals(state.getData(DireFormRenderer.IS_DEAD)),
                        Boolean.TRUE.equals(state.getData(DireFormRenderer.IS_HOWLING))
                );
                return anim != null ? state.setAndContinue(anim) : PlayState.STOP;
            })
            .setOverrideEasingType(EasingType.EASE_IN_OUT_SINE)
        );

        // ── Layer 3: Attack (topmost layer) ─────────────────────────────────────
        // 2 transition ticks (0.1 s): responds immediately without eating the
        // wind-up while still smoothing idle's math.sin arm oscillation.
        // Standing → claw swipe (paws); Crouching → biting lunge (jaws).
        // Driven by DireFormRenderer's per-entity attack timer so the full one-shot
        // completes even after Vanilla's ~6-tick swing flag drops to false.
        controllers.add(
            new AnimationController<DireFormAnimatable>("attack", 2, this::handleAttackState)
        );
    }

    public PlayState handleMovementState(com.geckolib.animation.state.AnimationTest<DireFormAnimatable> state) {
        RawAnimation anim = resolveMovementAnimation(
                Boolean.TRUE.equals(state.getData(DireFormRenderer.IS_DEAD)),
                Boolean.TRUE.equals(state.getData(DataTickets.IS_CROUCHING)),
                Boolean.TRUE.equals(state.getData(DataTickets.SPRINTING)),
                state.isMoving(),
                Boolean.TRUE.equals(state.getData(DireFormRenderer.IS_AWARE))
        );
        return anim != null ? state.setAndContinue(anim) : PlayState.STOP;
    }

    public PlayState handleAttackState(com.geckolib.animation.state.AnimationTest<DireFormAnimatable> state) {
        boolean isDead = Boolean.TRUE.equals(state.getData(DireFormRenderer.IS_DEAD));
        boolean isAttacking = Boolean.TRUE.equals(state.getData(DataTickets.SWINGING_ARM));
        boolean isBite = state.hasData(DireFormRenderer.ATTACK_IS_BITE)
                ? Boolean.TRUE.equals(state.getData(DireFormRenderer.ATTACK_IS_BITE))
                : Boolean.TRUE.equals(state.getData(DataTickets.IS_CROUCHING));
        RawAnimation anim = resolveAttackAnimation(isDead, isAttacking, isBite);
        if (anim == null) {
            this.lastAttackTriggerSeq.remove(state.controller());
            return PlayState.STOP;
        }
        Integer seq = state.getData(DireFormRenderer.ATTACK_TRIGGER_SEQ);
        if (seq != null) {
            Integer prevSeq = this.lastAttackTriggerSeq.put(state.controller(), seq);
            if (prevSeq != null && !prevSeq.equals(seq)) {
                state.controller().reset();
            }
        }
        return state.setAndContinue(anim);
    }

    public static @Nullable RawAnimation resolveMovementAnimation(
            boolean isDead,
            boolean isCrouching,
            boolean isSprinting,
            boolean isMoving,
            boolean isAware
    ) {
        if (isDead) {
            return null;
        }
        if (isCrouching) {
            return isMoving ? SNEAK_WALK_ANIM : SNEAK_ANIM;
        }
        if (isSprinting && isMoving) {
            return RUN_ANIM;
        }
        if (isMoving) {
            return WALK_ANIM;
        }
        if (isAware) {
            return AWARE_ANIM;
        }
        return IDLE_ANIM;
    }

    public static @Nullable RawAnimation resolveHowlAnimation(boolean isDead, boolean isHowling) {
        if (isDead || !isHowling) {
            return null;
        }
        return HOWL_ANIM;
    }

    public static int attackDurationTicks(boolean isCrouching) {
        return isCrouching ? ATTACK_BITE_DURATION_TICKS : ATTACK_PAW_DURATION_TICKS;
    }

    public static @Nullable RawAnimation resolveAttackAnimation(
            boolean isDead,
            boolean isSwingingArm,
            boolean isCrouching
    ) {
        if (isDead || !isSwingingArm) {
            return null;
        }
        return isCrouching ? ATTACK_BITE_ANIM : ATTACK_PAW_ANIM;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
