package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillServiceTest {

    private final PlayerTransformation werewolf = PlayerTransformation.DEFAULT
            .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
    private final PlayerTransformation human = PlayerTransformation.DEFAULT;

    @Test
    @DisplayName("Total registered werewolf abilities count is 28 skill-tree abilities plus 3 innate core abilities (31 total)")
    void testTotalWerewolfAbilitiesCount() {
        assertEquals(31, WerewolfSkills.getAll().size());
        assertEquals(3, WerewolfSkills.getByBranch(AbilityBranch.CORE).size());
        assertEquals(8, WerewolfSkills.getByBranch(AbilityBranch.ATTACK).size());
        assertEquals(8, WerewolfSkills.getByBranch(AbilityBranch.DEFENSE).size());
        assertEquals(12, WerewolfSkills.getByBranch(AbilityBranch.SUPPORT).size());
    }

    @Test
    @DisplayName("Players without an archetype skill tree are rejected immediately")
    void testNonWerewolfRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(10);
        SkillService.UnlockResult result = SkillService.validateUnlock(human, prog, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.NO_ARCHETYPE, result);
    }

    @Test
    @DisplayName("Unknown ability ID is rejected")
    void testUnknownAbilityRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(10);
        Identifier unknown = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/laser_eyes");
        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, unknown);
        assertEquals(SkillService.UnlockResult.UNKNOWN_ABILITY, result);
    }

    @Test
    @DisplayName("Already unlocked ability is rejected as duplicate")
    void testAlreadyUnlockedRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(WerewolfSkills.STRENGTH_1);

        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.ALREADY_UNLOCKED, result);
    }

    @Test
    @DisplayName("Unlocking without required parent prerequisite is rejected")
    void testMissingParentRejected() {
        // DIRE_FORM requires STRENGTH_1
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(10);
        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, WerewolfSkills.DIRE_FORM);
        assertEquals(SkillService.UnlockResult.MISSING_PARENT, result);
    }

    @Test
    @DisplayName("Unlocking without enough skill points is rejected")
    void testNotEnoughPointsRejected() {
        // STRENGTH_1 costs 1 SP, player has 0
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(0);
        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.NOT_ENOUGH_POINTS, result);
    }

    @Test
    @DisplayName("Full sequential attack branch progression from Strength I to Strength II")
    void testAttackProgressionChain() {
        PlayerProgression current = PlayerProgression.DEFAULT.withSkillPoints(5);

        // 1. Unlock STRENGTH_1 (cost 1)
        SkillService.UnlockResult res1 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.SUCCESS, res1);
        current = current.addSkillPoints(-1).unlockAbility(WerewolfSkills.STRENGTH_1);
        assertEquals(4, current.getSkillPoints());
        assertTrue(current.hasAbility(WerewolfSkills.STRENGTH_1));

        // 2. Unlock DIRE_FORM (cost 2, requires STRENGTH_1)
        SkillService.UnlockResult res2 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.DIRE_FORM);
        assertEquals(SkillService.UnlockResult.SUCCESS, res2);
        current = current.addSkillPoints(-2).unlockAbility(WerewolfSkills.DIRE_FORM);
        assertEquals(2, current.getSkillPoints());
        assertTrue(current.hasAbility(WerewolfSkills.DIRE_FORM));

        // 3. Unlock STRENGTH_2 (cost 2, requires DIRE_FORM)
        SkillService.UnlockResult res3 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.STRENGTH_2);
        assertEquals(SkillService.UnlockResult.SUCCESS, res3);
        current = current.addSkillPoints(-2).unlockAbility(WerewolfSkills.STRENGTH_2);
        assertEquals(0, current.getSkillPoints());
        assertTrue(current.hasAbility(WerewolfSkills.STRENGTH_2));

        // 4. Try STRENGTH_3 (cost 3, player has 0 SP) -> should fail with NOT_ENOUGH_POINTS
        SkillService.UnlockResult res4 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.STRENGTH_3);
        assertEquals(SkillService.UnlockResult.NOT_ENOUGH_POINTS, res4);
    }

    @Test
    @DisplayName("Exclusive group branch locking in Attack Branch: Strength III locks Rending Slashes")
    void testExclusiveGroupAttackSplit() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .withSkillPoints(20)
                .unlockAbility(WerewolfSkills.STRENGTH_1)
                .unlockAbility(WerewolfSkills.DIRE_FORM)
                .unlockAbility(WerewolfSkills.STRENGTH_2);

        // Both lines in attack_split are available initially
        assertEquals(SkillService.UnlockResult.SUCCESS, SkillService.validateUnlock(werewolf, prog, WerewolfSkills.STRENGTH_3));
        assertEquals(SkillService.UnlockResult.SUCCESS, SkillService.validateUnlock(werewolf, prog, WerewolfSkills.RENDING_SLASHES));

        // Unlock STRENGTH_3 (Line A)
        PlayerProgression lineAChoice = prog.unlockAbility(WerewolfSkills.STRENGTH_3);

        // RENDING_SLASHES and its child BLOODLUST must now be EXCLUDED
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAChoice, WerewolfSkills.RENDING_SLASHES));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAChoice, WerewolfSkills.BLOODLUST));
        assertTrue(SkillService.isAbilityExcluded(lineAChoice, WerewolfSkills.RENDING_SLASHES));
        assertTrue(SkillService.isAbilityExcluded(lineAChoice, WerewolfSkills.BLOODLUST));

        // Line A child (BLEEDING) can still be unlocked
        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, lineAChoice, WerewolfSkills.BLEEDING));
    }

    @Test
    @DisplayName("Triple exclusive group branch locking in Support Branch: choosing Line A locks Lines B and C")
    void testSupportTripleSplit() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .withSkillPoints(30)
                .unlockAbility(WerewolfSkills.NIGHT_PROWLER)
                .unlockAbility(WerewolfSkills.PACK_SPIRIT)
                .unlockAbility(WerewolfSkills.UNPLEASANT_PRESENCE);

        // Unlock BORN_LEADER (Line A)
        PlayerProgression lineAProg = prog.unlockAbility(WerewolfSkills.BORN_LEADER);

        // Lines B and C should be excluded
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.BESTIAL_INSTINCTS));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.BURY));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.TRACKING));

        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.HUMAN_METABOLISM));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.MOON_SERVANT));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.VOLUNTARY_SHAPESHIFTER));

        // Line A descendants can proceed
        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, lineAProg, WerewolfSkills.WOLF_MASTER));
        PlayerProgression fullLineA = lineAProg.unlockAbility(WerewolfSkills.WOLF_MASTER);
        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, fullLineA, WerewolfSkills.ALPHA_STRIKE));
    }

    @Test
    @DisplayName("Ultimate ability with ANY parent requirement: Bestial Rage unlocked via Bleeding OR Bloodlust")
    void testBestialRageAnyParent() {
        // Base tree up to split
        PlayerProgression base = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(WerewolfSkills.STRENGTH_1)
                .unlockAbility(WerewolfSkills.DIRE_FORM)
                .unlockAbility(WerewolfSkills.STRENGTH_2);

        // 1. Without bleeding or bloodlust -> MISSING_PARENT
        assertEquals(SkillService.UnlockResult.MISSING_PARENT,
                SkillService.validateUnlock(werewolf, base, WerewolfSkills.BESTIAL_RAGE));

        // 2. Path A: unlocked STRENGTH_3 and BLEEDING
        PlayerProgression pathA = base
                .unlockAbility(WerewolfSkills.STRENGTH_3)
                .unlockAbility(WerewolfSkills.BLEEDING);

        // Bestial Rage should succeed even though Bloodlust is locked/excluded
        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, pathA, WerewolfSkills.BESTIAL_RAGE));

        // 3. Path B: unlocked RENDING_SLASHES and BLOODLUST
        PlayerProgression pathB = base
                .unlockAbility(WerewolfSkills.RENDING_SLASHES)
                .unlockAbility(WerewolfSkills.BLOODLUST);

        // Bestial Rage should succeed even though Bleeding is locked/excluded
        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, pathB, WerewolfSkills.BESTIAL_RAGE));
    }

    @Test
    @DisplayName("Ultimate ability with ANY parent requirement: Hyper Armor unlocked via Armor III OR Wither Reduction")
    void testHyperArmorAnyParent() {
        // Base defense tree up to split
        PlayerProgression base = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(WerewolfSkills.FASTER_REGENERATION)
                .unlockAbility(WerewolfSkills.SURVIVAL_INSTINCT)
                .unlockAbility(WerewolfSkills.ARMOR_1);

        // 1. Without armor_3 or wither_reduction -> MISSING_PARENT
        assertEquals(SkillService.UnlockResult.MISSING_PARENT,
                SkillService.validateUnlock(werewolf, base, WerewolfSkills.HYPER_ARMOR));

        // 2. Line A: Armor 2 + Armor 3
        PlayerProgression lineA = base
                .unlockAbility(WerewolfSkills.ARMOR_2)
                .unlockAbility(WerewolfSkills.ARMOR_3);

        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, lineA, WerewolfSkills.HYPER_ARMOR));

        // 3. Line B: Poison Reduction 2 + Wither Reduction
        PlayerProgression lineB = base
                .unlockAbility(WerewolfSkills.POISON_REDUCTION_2)
                .unlockAbility(WerewolfSkills.WITHER_REDUCTION);

        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(werewolf, lineB, WerewolfSkills.HYPER_ARMOR));
    }

    @Test
    @DisplayName("Beastless, Carnage, single regen path, pack buff expiry, and ActivateAbilityPayload codec")
    void testStabilization20BSkillAndNetworkRules() {
        var humanWerewolf = new PlayerTransformation(Optional.of(NocturnaConstants.ARCHETYPE_WEREWOLF), NocturnaConstants.FORM_HUMAN);
        var wolfWerewolf = new PlayerTransformation(Optional.of(NocturnaConstants.ARCHETYPE_WEREWOLF), NocturnaConstants.FORM_WEREWOLF_WOLF);
        var direWerewolf = new PlayerTransformation(Optional.of(NocturnaConstants.ARCHETYPE_WEREWOLF), NocturnaConstants.FORM_WEREWOLF_DIRE);

        var beastlessQuests = new cz.wolfyr.nocturna.core.attachment.PlayerQuests(
                100, Set.of(), java.util.Map.of(), Optional.empty(), Optional.of(cz.wolfyr.nocturna.core.quest.QuestService.PASSIVE_BEASTLESS));
        var carnageQuests = new cz.wolfyr.nocturna.core.attachment.PlayerQuests(
                -100, Set.of(), java.util.Map.of(), Optional.empty(), Optional.of(cz.wolfyr.nocturna.core.quest.QuestService.PASSIVE_CARNAGE));

        // Beastless active ONLY in werewolf human form with PASSIVE_BEASTLESS
        assertTrue(SkillService.isBeastlessActive(humanWerewolf, beastlessQuests));
        assertFalse(SkillService.isBeastlessActive(wolfWerewolf, beastlessQuests));
        assertFalse(SkillService.isBeastlessActive(direWerewolf, beastlessQuests));
        assertFalse(SkillService.isBeastlessActive(humanWerewolf, carnageQuests));
        assertFalse(SkillService.isBeastlessActive(human, beastlessQuests));

        // Carnage active ONLY in werewolf Dire form with PASSIVE_CARNAGE
        assertTrue(SkillService.isCarnageActive(direWerewolf, carnageQuests));
        assertFalse(SkillService.isCarnageActive(wolfWerewolf, carnageQuests));
        assertFalse(SkillService.isCarnageActive(humanWerewolf, carnageQuests));
        assertFalse(SkillService.isCarnageActive(direWerewolf, beastlessQuests));
        assertFalse(SkillService.isCarnageActive(human, carnageQuests));

        // Single server-side passive regen amounts
        PlayerProgression noRegen = PlayerProgression.DEFAULT;
        PlayerProgression basicRegen = PlayerProgression.DEFAULT.unlockAbility(WerewolfSkills.REGENERATION);
        PlayerProgression fasterRegen = basicRegen.unlockAbility(WerewolfSkills.FASTER_REGENERATION);
        assertEquals(0.0F, SkillService.calculatePassiveRegenAmount(human, fasterRegen), 0.001F);
        assertEquals(0.0F, SkillService.calculatePassiveRegenAmount(humanWerewolf, noRegen), 0.001F);
        assertEquals(1.0F, SkillService.calculatePassiveRegenAmount(humanWerewolf, basicRegen), 0.001F);
        assertEquals(1.5F, SkillService.calculatePassiveRegenAmount(humanWerewolf, fasterRegen), 0.001F);
        assertEquals(1.5F, SkillService.calculatePassiveRegenAmount(direWerewolf, noRegen), 0.001F);
        assertEquals(2.0F, SkillService.calculatePassiveRegenAmount(direWerewolf, fasterRegen), 0.001F);

        // Pack buff expiry & Born Leader aura validation without owner nearby
        assertTrue(SkillService.isPackBuffExpired(1000L, 1000L));
        assertFalse(SkillService.isPackBuffExpired(999L, 1000L));
        assertTrue(SkillService.isBornLeaderAuraValid(100L, 180L, true, true, true, 400.0D));
        assertFalse(SkillService.isBornLeaderAuraValid(180L, 180L, true, true, true, 100.0D));
        assertFalse(SkillService.isBornLeaderAuraValid(100L, 180L, false, true, true, 100.0D));
        assertFalse(SkillService.isBornLeaderAuraValid(100L, 180L, true, false, true, 100.0D));
        assertFalse(SkillService.isBornLeaderAuraValid(100L, 180L, true, true, false, 100.0D));
        assertFalse(SkillService.isBornLeaderAuraValid(100L, 180L, true, true, true, 401.0D));

        // ActivateAbilityPayload round-trip
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
        cz.wolfyr.nocturna.core.network.ActivateAbilityPayload.STREAM_CODEC.encode(
                buf, cz.wolfyr.nocturna.core.network.ActivateAbilityPayload.INSTANCE);
        cz.wolfyr.nocturna.core.network.ActivateAbilityPayload decoded =
                cz.wolfyr.nocturna.core.network.ActivateAbilityPayload.STREAM_CODEC.decode(buf);
        assertEquals(cz.wolfyr.nocturna.core.network.ActivateAbilityPayload.INSTANCE, decoded);
        assertEquals(0, buf.readableBytes());
    }
}
