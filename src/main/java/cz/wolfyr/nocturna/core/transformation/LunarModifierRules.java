package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

/**
 * Pure, testable rules for evaluating werewolf lunar/daylight modifier states.
 */
public final class LunarModifierRules {

    public enum LunarFormState {
        FULL_MOON_APEX,
        NEUTRAL,
        DAYLIGHT_WEAKENED
    }

    private LunarModifierRules() {}

    /**
     * Evaluates the lunar/daylight modifier state for a player.
     */
    public static LunarFormState evaluateState(
            Identifier form,
            boolean isOverworld,
            boolean isNight,
            boolean isFullMoon,
            boolean isCreative
    ) {
        if (form == null || NocturnaConstants.FORM_HUMAN.equals(form) || !isOverworld) {
            return LunarFormState.NEUTRAL;
        }
        if (isNight) {
            return isFullMoon ? LunarFormState.FULL_MOON_APEX : LunarFormState.NEUTRAL;
        }
        return isCreative ? LunarFormState.NEUTRAL : LunarFormState.DAYLIGHT_WEAKENED;
    }

    /**
     * Convenience overload using raw world dayTime and moonPhase.
     */
    public static LunarFormState evaluateState(
            Identifier form,
            boolean isOverworld,
            long dayTime,
            int moonPhase,
            boolean isCreative
    ) {
        return evaluateState(
                form,
                isOverworld,
                MoonPhaseHelper.isNight(dayTime),
                MoonPhaseHelper.isFullMoon(moonPhase),
                isCreative
        );
    }
}
