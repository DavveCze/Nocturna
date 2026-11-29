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
                Optional.of(moralPath)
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
}
