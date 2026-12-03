package cz.wolfyr.nocturna.core.attachment;

import com.mojang.serialization.DataResult;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTransformationTest {

    @Test
    @DisplayName("Default transformation has no archetype and is human form")
    void testDefaultState() {
        PlayerTransformation def = PlayerTransformation.DEFAULT;
        assertFalse(def.hasArchetype());
        assertTrue(def.isHuman());
        assertEquals(NocturnaConstants.FORM_HUMAN, def.getActiveFormId());
    }

    @Test
    @DisplayName("Setting werewolf archetype preserves human form initially")
    void testSetArchetype() {
        PlayerTransformation transformed = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        assertTrue(transformed.hasArchetype());
        assertTrue(transformed.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));
        assertTrue(transformed.isHuman());
    }

    @Test
    @DisplayName("Transforming to wolf form updates form ID")
    void testTransformToWolfForm() {
        PlayerTransformation werewolf = PlayerTransformation.DEFAULT
                .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                .withForm(NocturnaConstants.FORM_WEREWOLF_WOLF);

        assertTrue(werewolf.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF));
        assertFalse(werewolf.isHuman());
    }

    @Test
    @DisplayName("Death resets form to nocturna:human while keeping archetype")
    void testResetFormOnDeath() {
        PlayerTransformation activeWolf = PlayerTransformation.DEFAULT
                .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                .withForm(NocturnaConstants.FORM_WEREWOLF_WOLF);

        PlayerTransformation respawned = activeWolf.resetFormOnDeath();
        assertTrue(respawned.isHuman());
        assertEquals(NocturnaConstants.FORM_HUMAN, respawned.getActiveFormId());
        assertTrue(respawned.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));
    }

    @Test
    @DisplayName("PlayerTransformation serializes to NBT and deserializes correctly")
    void testTransformationCodec() {
        PlayerTransformation original = new PlayerTransformation(
                Optional.of(NocturnaConstants.ARCHETYPE_WEREWOLF),
                NocturnaConstants.FORM_WEREWOLF_WOLF
        );

        DataResult<Tag> encodedResult = PlayerTransformation.CODEC.encodeStart(NbtOps.INSTANCE, original);
        assertTrue(encodedResult.result().isPresent(), "Encoding to NBT should succeed");
        Tag tag = encodedResult.result().get();

        DataResult<PlayerTransformation> decodedResult = PlayerTransformation.CODEC.parse(NbtOps.INSTANCE, tag);
        assertTrue(decodedResult.result().isPresent(), "Decoding from NBT should succeed");
        PlayerTransformation decoded = decodedResult.result().get();

        assertEquals(original, decoded);
    }

    @Test
    @DisplayName("PlayerProgression adds XP, advances level, and computes SP")
    void testProgressionXpAndPoints() {
        PlayerProgression prog = PlayerProgression.DEFAULT;
        assertEquals(1, prog.getLevel());
        assertEquals(0, prog.getExperience());
        assertEquals(0, prog.getSkillPoints());

        // 400 XP reaches Level 3 (Level 2 @ 150 [+2 SP], Level 3 @ 400 [+3 SP]) -> 5 skill points
        PlayerProgression updated = prog.addExperience(450);
        assertEquals(3, updated.getLevel());
        assertEquals(450, updated.getExperience());
        assertEquals(5, updated.getSkillPoints());
    }

    @Test
    @DisplayName("Unlocking ability adds to set idempotently")
    void testAbilityUnlock() {
        Identifier skillId = NocturnaConstants.SKILL_WOLF_FORM;
        PlayerProgression prog = PlayerProgression.DEFAULT;
        assertFalse(prog.hasAbility(skillId));

        PlayerProgression unlocked = prog.unlockAbility(skillId);
        assertTrue(unlocked.hasAbility(skillId));
        assertEquals(1, unlocked.getUnlockedAbilities().size());

        // Unlocking again does not duplicate
        PlayerProgression again = unlocked.unlockAbility(skillId);
        assertEquals(1, again.getUnlockedAbilities().size());
    }

    @Test
    @DisplayName("PlayerProgression serializes to NBT and deserializes correctly")
    void testProgressionCodec() {
        Identifier moralPath = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "feral");
        PlayerProgression original = new PlayerProgression(
                4,
                800,
                3,
                Set.of(NocturnaConstants.SKILL_WOLF_FORM, Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/strength_1")),
                Map.of(NocturnaConstants.SKILL_WOLF_FORM, 60),
                Optional.of(moralPath),
                Optional.empty(),
                0,
                -1L,
                -1L,
                Optional.empty()
        );

        DataResult<Tag> encodedResult = PlayerProgression.CODEC.encodeStart(NbtOps.INSTANCE, original);
        assertTrue(encodedResult.result().isPresent(), "Progression NBT encoding should succeed");
        Tag tag = encodedResult.result().get();

        DataResult<PlayerProgression> decodedResult = PlayerProgression.CODEC.parse(NbtOps.INSTANCE, tag);
        assertTrue(decodedResult.result().isPresent(), "Progression NBT decoding should succeed");
        PlayerProgression decoded = decodedResult.result().get();

        assertEquals(original, decoded);
    }
}
