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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProgressionTest {

    @Test
    @DisplayName("Default progression is level 1, 0 XP, 0 SP, no abilities")
    void testDefaultState() {
        PlayerProgression def = PlayerProgression.DEFAULT;
        assertEquals(1, def.getLevel());
        assertEquals(0, def.getExperience());
        assertEquals(0, def.getSkillPoints());
        assertTrue(def.getUnlockedAbilities().isEmpty());
        assertTrue(def.getCooldowns().isEmpty());
        assertTrue(def.getMoralPath().isEmpty());
    }

    @Test
    @DisplayName("Unlocking abilities adds to set without mutating original")
    void testUnlockAbility() {
        PlayerProgression base = PlayerProgression.DEFAULT;
        PlayerProgression updated = base.unlockAbility(NocturnaConstants.SKILL_WOLF_FORM);

        assertTrue(base.getUnlockedAbilities().isEmpty());
        assertTrue(updated.hasAbility(NocturnaConstants.SKILL_WOLF_FORM));
        assertEquals(1, updated.getUnlockedAbilities().size());
    }

    @Test
    @DisplayName("Adding experience increments XP and triggers level-up")
    void testAddExperience() {
        PlayerProgression base = PlayerProgression.DEFAULT; // level 1, 0 XP
        // XP required for level 2 is 100
        PlayerProgression updated = base.addExperience(150);

        assertEquals(2, updated.getLevel());
        assertEquals(150, updated.getExperience());
        assertEquals(2, updated.getSkillPoints()); // Level 2 grants 2 SP
    }

    @Test
    @DisplayName("Spending skill points reduces available SP")
    void testSpendSkillPoints() {
        PlayerProgression base = PlayerProgression.DEFAULT.withSkillPoints(5);
        PlayerProgression updated = base.addSkillPoints(-2);

        assertEquals(3, updated.getSkillPoints());
    }

    @Test
    @DisplayName("Serialization to NBT via CODEC and deserialization preserves all fields")
    void testSerializationRoundTrip() {
        Identifier wolfForm = NocturnaConstants.SKILL_WOLF_FORM;
        Identifier moralPath = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "path_harmony");

        PlayerProgression original = new PlayerProgression(
                5,
                75,
                3,
                Set.of(wolfForm),
                Map.of(wolfForm, 120),
                Optional.of(moralPath),
                Optional.empty(),
                0,
                -1L,
                -1L,
                Optional.empty()
        );

        DataResult<Tag> encodeResult = PlayerProgression.CODEC.encodeStart(NbtOps.INSTANCE, original);
        assertTrue(encodeResult.isSuccess(), "Encoding should succeed: " + encodeResult.error().orElse(null));
        Tag tag = encodeResult.getOrThrow();

        DataResult<PlayerProgression> decodeResult = PlayerProgression.CODEC.parse(NbtOps.INSTANCE, tag);
        assertTrue(decodeResult.isSuccess(), "Decoding should succeed: " + decodeResult.error().orElse(null));
        PlayerProgression deserialized = decodeResult.getOrThrow();

        assertEquals(5, deserialized.getLevel());
        assertEquals(75, deserialized.getExperience());
        assertEquals(3, deserialized.getSkillPoints());
        assertTrue(deserialized.hasAbility(wolfForm));
        assertEquals(120, deserialized.getCooldowns().get(wolfForm));
        assertEquals(Optional.of(moralPath), deserialized.getMoralPath());
    }

    @Test
    @DisplayName("Cooldown tracking, tick countdown, and automatic cleanup at zero")
    void testCooldownTrackingAndCountdown() {
        Identifier skillA = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/bestial_rage");
        Identifier skillB = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/bloodlust");

        PlayerProgression base = PlayerProgression.DEFAULT;
        assertFalse(base.hasAnyCooldown());
        assertEquals(0, base.getCooldown(skillA));
        assertTrue(base.isCooldownReady(skillA));

        // Set cooldowns
        PlayerProgression withCooldowns = base.setCooldown(skillA, 3).setCooldown(skillB, 1);
        assertTrue(withCooldowns.hasAnyCooldown());
        assertEquals(3, withCooldowns.getCooldown(skillA));
        assertEquals(1, withCooldowns.getCooldown(skillB));
        assertFalse(withCooldowns.isCooldownReady(skillA));
        assertFalse(withCooldowns.isCooldownReady(skillB));

        // Tick 1: skillB reaches 0 and is removed, skillA becomes 2
        PlayerProgression tick1 = withCooldowns.tickCooldowns();
        assertEquals(2, tick1.getCooldown(skillA));
        assertEquals(0, tick1.getCooldown(skillB));
        assertFalse(tick1.isCooldownReady(skillA));
        assertTrue(tick1.isCooldownReady(skillB));
        assertFalse(tick1.getCooldowns().containsKey(skillB));

        // Tick 2: skillA becomes 1
        PlayerProgression tick2 = tick1.tickCooldowns();
        assertEquals(1, tick2.getCooldown(skillA));

        // Tick 3: skillA reaches 0 and is removed; map is now empty
        PlayerProgression tick3 = tick2.tickCooldowns();
        assertEquals(0, tick3.getCooldown(skillA));
        assertTrue(tick3.isCooldownReady(skillA));
        assertFalse(tick3.hasAnyCooldown());
        assertTrue(tick3.getCooldowns().isEmpty());

        // Subsequent ticks on empty map return immediately without error
        assertSame(tick3, tick3.tickCooldowns());
    }

    @Test
    @DisplayName("All mutation methods preserve every field including trial day and selected active ability")
    void testMutationsPreserveAllFields() {
        UUID pendantId = UUID.randomUUID();
        Identifier moralPath = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "path_harmony");
        Identifier selectedAbility = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/howl");
        Identifier abilityA = NocturnaConstants.SKILL_WOLF_FORM;
        Identifier abilityB = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/dire_form");

        PlayerProgression base = new PlayerProgression(
                2,
                120,
                4,
                Set.of(abilityA),
                Map.of(abilityA, 15),
                Optional.of(moralPath),
                Optional.of(pendantId),
                1,
                42L,
                7L,
                Optional.of(selectedAbility)
        );

        PlayerProgression afterXp = base.addExperience(50);
        assertEquals(7L, afterXp.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterXp.getSelectedActiveAbility());
        assertEquals(Optional.of(pendantId), afterXp.getActivePendantId());
        assertEquals(1, afterXp.getPendantCharges());
        assertEquals(42L, afterXp.getSuppressedFullMoonDay());

        PlayerProgression afterSp = base.withSkillPoints(10);
        assertEquals(7L, afterSp.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterSp.getSelectedActiveAbility());

        PlayerProgression afterUnlock = base.unlockAbility(abilityB);
        assertEquals(7L, afterUnlock.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterUnlock.getSelectedActiveAbility());

        Identifier newMoral = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "path_feral");
        PlayerProgression afterMoral = base.withMoralPath(newMoral);
        assertEquals(7L, afterMoral.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterMoral.getSelectedActiveAbility());

        UUID newPendant = UUID.randomUUID();
        PlayerProgression afterPendant = base.withActivePendantId(newPendant);
        assertEquals(7L, afterPendant.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterPendant.getSelectedActiveAbility());

        PlayerProgression afterCharges = base.withPendantCharges(0);
        assertEquals(7L, afterCharges.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterCharges.getSelectedActiveAbility());

        PlayerProgression afterSuppressed = base.withSuppressedFullMoonDay(99L);
        assertEquals(7L, afterSuppressed.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterSuppressed.getSelectedActiveAbility());

        PlayerProgression afterTrial = base.withFirstFullMoonTrialDay(14L);
        assertEquals(14L, afterTrial.getFirstFullMoonTrialDay());
        assertEquals(Optional.of(selectedAbility), afterTrial.getSelectedActiveAbility());
    }

    @Test
    @DisplayName("equals and hashCode account for pendant, full moon, and selected ability fields")
    void testEqualsAndHashCodeIncludeAllFields() {
        UUID pendantA = UUID.randomUUID();
        UUID pendantB = UUID.randomUUID();
        Identifier selected = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/howl");

        PlayerProgression base = new PlayerProgression(
                1, 0, 0, Set.of(), Map.of(), Optional.empty(),
                Optional.of(pendantA), 1, 10L, 5L, Optional.of(selected)
        );
        PlayerProgression copy = new PlayerProgression(
                1, 0, 0, Set.of(), Map.of(), Optional.empty(),
                Optional.of(pendantA), 1, 10L, 5L, Optional.of(selected)
        );

        assertEquals(base, copy);
        assertEquals(base.hashCode(), copy.hashCode());

        assertNotEquals(base, base.withActivePendantId(pendantB));
        assertNotEquals(base, base.withPendantCharges(0));
        assertNotEquals(base, base.withSuppressedFullMoonDay(11L));
        assertNotEquals(base, base.withFirstFullMoonTrialDay(6L));
        assertNotEquals(base, base.withSelectedActiveAbility(Optional.empty()));
    }
}
