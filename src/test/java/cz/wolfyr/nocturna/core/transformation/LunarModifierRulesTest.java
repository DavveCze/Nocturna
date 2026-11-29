package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.transformation.LunarModifierRules.LunarFormState;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LunarModifierRulesTest {

    @Test
    void humanFormIsAlwaysNeutral() {
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_HUMAN, true, true, true, false));
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_HUMAN, true, false, false, false));
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(null, true, true, true, false));
    }

    @Test
    void nonOverworldDimensionIsAlwaysNeutral() {
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_WOLF, false, true, true, false));
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_DIRE, false, false, false, false));
    }

    @Test
    void fullMoonNightGrantsApexForTransformedWerewolf() {
        assertEquals(LunarFormState.FULL_MOON_APEX,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_WOLF, true, true, true, false));
        assertEquals(LunarFormState.FULL_MOON_APEX,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_DIRE, true, true, true, true));
    }

    @Test
    void regularNightIsNeutral() {
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_WOLF, true, true, false, false));
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_DIRE, true, true, false, false));
    }

    @Test
    void daylightWeakensTransformedWerewolfInSurvivalButNotCreative() {
        assertEquals(LunarFormState.DAYLIGHT_WEAKENED,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_WOLF, true, false, false, false));
        assertEquals(LunarFormState.DAYLIGHT_WEAKENED,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_DIRE, true, false, true, false));
        assertEquals(LunarFormState.NEUTRAL,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_WOLF, true, false, false, true));
    }

    @Test
    void convenienceOverloadUsesMoonPhaseHelper() {
        // Day 0, tick 13000 -> night + full moon (phase 0)
        assertEquals(LunarFormState.FULL_MOON_APEX,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_WOLF, true, 13000L, 0, false));
        // Day 0, tick 6000 -> day in survival
        assertEquals(LunarFormState.DAYLIGHT_WEAKENED,
                LunarModifierRules.evaluateState(NocturnaConstants.FORM_WEREWOLF_DIRE, true, 6000L, 0, false));
    }
}
