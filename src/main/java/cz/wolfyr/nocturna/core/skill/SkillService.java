package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.block.ModBlocks;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Server-authoritative service for skill tree validation, ability unlocking,
 * and applying passive attribute/effect bonuses.
 */
public final class SkillService {

    public static final Identifier MODIFIER_STRENGTH =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_strength");
    private static final Identifier MODIFIER_FORM_SCALE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_form_level_scale");

    public static final Identifier MODIFIER_ARMOR =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_armor");

    public static final Identifier MODIFIER_ARMOR_TOUGHNESS =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_armor_toughness");

    public static final Identifier MODIFIER_BEASTLESS_ATTACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "beastless_attack_damage");
    public static final Identifier MODIFIER_BEASTLESS_ARMOR =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "beastless_armor");
    public static final Identifier MODIFIER_BEASTLESS_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "beastless_movement_speed");
    public static final double BEASTLESS_ATTACK_DAMAGE = 1.5D;
    public static final double BEASTLESS_ARMOR = 3.0D;
    public static final double BEASTLESS_SPEED_MULTIPLIER = 0.10D;
    public static final float BEASTLESS_HEAL_AMOUNT = 0.5F;
    public static final int BEASTLESS_HEAL_INTERVAL_TICKS = 60;
    public static final int PASSIVE_REGEN_INTERVAL_TICKS = 40;

    public static final Identifier MODIFIER_BESTIAL_RAGE_ATTACK_DAMAGE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_rage_attack_damage");

    public static final Identifier MODIFIER_BESTIAL_RAGE_MOVEMENT_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_rage_movement_speed");

    public static final Identifier MODIFIER_BESTIAL_RAGE_ATTACK_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_rage_attack_speed");

    public static final int BESTIAL_RAGE_DURATION_TICKS = 300; // 15 seconds
    public static final int BESTIAL_RAGE_COOLDOWN_TICKS = 900; // 45 seconds

    public static final Identifier MODIFIER_HYPER_ARMOR_KNOCKBACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hyper_armor_knockback");
    public static final int HYPER_ARMOR_DURATION_TICKS = 200; // 10 seconds
    public static final int HYPER_ARMOR_COOLDOWN_TICKS = 1200; // 60 seconds

    public static final Identifier MODIFIER_SURVIVAL_INSTINCT_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "survival_instinct_speed");
    public static final int SURVIVAL_INSTINCT_DURATION_TICKS = 160; // 8 seconds
    public static final int SURVIVAL_INSTINCT_SPEED_DURATION_TICKS = 100; // 5 seconds
    public static final int SURVIVAL_INSTINCT_COOLDOWN_TICKS = 1200; // 60 seconds

    public static final Identifier MODIFIER_PACK_SPIRIT_ATTACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "pack_spirit_attack");
    public static final Identifier MODIFIER_PACK_SPIRIT_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "pack_spirit_speed");

    public static final Identifier MODIFIER_BORN_LEADER_ATTACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "born_leader_attack");
    public static final Identifier MODIFIER_BORN_LEADER_ARMOR =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "born_leader_armor");

    public static final Identifier MODIFIER_ALPHA_STRIKE_ATTACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "alpha_strike_attack");
    public static final Identifier MODIFIER_ALPHA_STRIKE_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "alpha_strike_speed");
    public static final int ALPHA_STRIKE_DURATION_TICKS = 200; // 10 seconds
    public static final int ALPHA_STRIKE_COOLDOWN_TICKS = 600; // 30 seconds
    public static final long BORN_LEADER_AURA_TTL_TICKS = 80L; // 4 seconds, refreshed every 40 ticks
    public static final double BORN_LEADER_RANGE_SQ = 20.0D * 20.0D;
    public static final String KEY_ALPHA_STRIKE_UNTIL = "nocturna_alpha_strike_until";
    public static final String KEY_BORN_LEADER_UNTIL = "nocturna_born_leader_until";

    public static final Identifier MODIFIER_BESTIAL_INSTINCTS_STEP =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_instincts_step");
    public static final Identifier MODIFIER_BESTIAL_INSTINCTS_JUMP =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_instincts_jump");
    public static final Identifier MODIFIER_BESTIAL_INSTINCTS_FALL =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_instincts_fall");

    public static final int BURY_COOLDOWN_TICKS = 300; // 15 seconds
    public static final int TRACKING_COOLDOWN_TICKS = 400; // 20 seconds

    public static final Identifier MODIFIER_CARNAGE_DAMAGE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "carnage_attack_damage");
    public static final Identifier MODIFIER_CARNAGE_HEALTH =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "carnage_max_health");
    private static final java.util.Map<java.util.UUID, Integer> CARNAGE_STACKS = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean isCarnageActive(
            PlayerTransformation trans,
            cz.wolfyr.nocturna.core.attachment.PlayerQuests quests
    ) {
        return trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                && trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)
                && quests.getActiveHiddenPassive()
                        .map(cz.wolfyr.nocturna.core.quest.QuestService.PASSIVE_CARNAGE::equals)
                        .orElse(false);
    }

    public static void addCarnageStack(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        var quests = player.getData(ModAttachments.QUESTS);
        if (!isCarnageActive(trans, quests)) {
            return;
        }
        int stacks = Math.min(5, CARNAGE_STACKS.getOrDefault(player.getUUID(), 0) + 1);
        CARNAGE_STACKS.put(player.getUUID(), stacks);
        applyTempMultipliedModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_CARNAGE_DAMAGE, 0.03D * stacks);
        applyTempMultipliedModifier(player.getAttribute(Attributes.MAX_HEALTH), MODIFIER_CARNAGE_HEALTH, 0.02D * stacks);
    }

    public static void resetCarnageStacks(ServerPlayer player) {
        CARNAGE_STACKS.remove(player.getUUID());
        applyTempMultipliedModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_CARNAGE_DAMAGE, 0.0D);
        applyTempMultipliedModifier(player.getAttribute(Attributes.MAX_HEALTH), MODIFIER_CARNAGE_HEALTH, 0.0D);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    public enum ActivationResult {
        SUCCESS,
        NO_ARCHETYPE,
        NOT_UNLOCKED,
        ON_COOLDOWN,
        UNKNOWN_ABILITY
    }

    public enum UnlockResult {
        SUCCESS,
        NO_ARCHETYPE,
        UNKNOWN_ABILITY,
        ALREADY_UNLOCKED,
        EXCLUDED_BY_BRANCH,
        MISSING_PARENT,
        NOT_ENOUGH_POINTS
    }

    /**
     * Checks if the given ability is excluded for the player due to choosing
     * a conflicting exclusive branch or having all parent paths blocked by excluded ancestors.
     */
    public static boolean isAbilityExcluded(PlayerProgression prog, Identifier abilityId) {
        Optional<ArchetypeSkillTree> treeOpt = SkillRegistry.findTreeForSkill(abilityId);
        if (treeOpt.isEmpty()) {
            return false;
        }
        return isAbilityExcluded(treeOpt.get(), prog, abilityId);
    }

    /**
     * Archetype-scoped exclusion check for choosing a conflicting exclusive branch
     * or having all parent paths blocked by excluded ancestors.
     */
    public static boolean isAbilityExcluded(Identifier archetypeId, PlayerProgression prog, Identifier abilityId) {
        Optional<ArchetypeSkillTree> treeOpt = SkillRegistry.getTree(archetypeId);
        if (treeOpt.isEmpty()) {
            return false;
        }
        return isAbilityExcluded(treeOpt.get(), prog, abilityId);
    }

    private static boolean isAbilityExcluded(ArchetypeSkillTree tree, PlayerProgression prog, Identifier abilityId) {
        Optional<AbilityDefinition> defOpt = tree.getSkill(abilityId);
        if (defOpt.isEmpty()) {
            return false;
        }

        AbilityDefinition def = defOpt.get();

        // 1. If ability belongs to an exclusive group, check if any ability in a conflicting group is unlocked
        if (def.exclusiveGroup().isPresent()) {
            String myGroup = def.exclusiveGroup().get();
            for (Identifier unlockedId : prog.getUnlockedAbilities()) {
                Optional<AbilityDefinition> unlockedDef = tree.getSkill(unlockedId);
                if (unlockedDef.isPresent() && unlockedDef.get().exclusiveGroup().isPresent()) {
                    String unlockedGroup = unlockedDef.get().exclusiveGroup().get();
                    if (tree.areGroupsConflicting(myGroup, unlockedGroup)) {
                        return true;
                    }
                }
            }
        }

        // 2. Check if parents make this ability unreachable:
        // - If parent requirement is ALL: if ANY parent is excluded, this ability is excluded.
        // - If parent requirement is ANY: this ability is excluded only if ALL parents are excluded (and parents is non-empty).
        if (!def.parents().isEmpty()) {
            if (def.parentRequirement() == ParentRequirement.ALL) {
                for (Identifier parentId : def.parents()) {
                    if (isAbilityExcluded(tree, prog, parentId)) {
                        return true;
                    }
                }
            } else {
                // ANY
                boolean allParentsExcluded = true;
                for (Identifier parentId : def.parents()) {
                    if (!isAbilityExcluded(tree, prog, parentId)) {
                        allParentsExcluded = false;
                        break;
                    }
                }
                if (allParentsExcluded) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Pure validation logic suitable for both live server logic and JUnit testing.
     */
    public static UnlockResult validateUnlock(PlayerTransformation trans, PlayerProgression prog, Identifier abilityId) {
        Optional<Identifier> archetypeOpt = trans.getArchetypeId();
        if (archetypeOpt.isEmpty()) {
            return UnlockResult.NO_ARCHETYPE;
        }

        Optional<ArchetypeSkillTree> treeOpt = SkillRegistry.getTree(archetypeOpt.get());
        if (treeOpt.isEmpty()) {
            return UnlockResult.NO_ARCHETYPE;
        }

        ArchetypeSkillTree tree = treeOpt.get();
        Optional<AbilityDefinition> defOpt = tree.getSkill(abilityId);
        if (defOpt.isEmpty()) {
            return UnlockResult.UNKNOWN_ABILITY;
        }

        AbilityDefinition def = defOpt.get();

        if (prog.hasAbility(abilityId)) {
            return UnlockResult.ALREADY_UNLOCKED;
        }

        if (isAbilityExcluded(tree, prog, abilityId)) {
            return UnlockResult.EXCLUDED_BY_BRANCH;
        }

        if (!def.parents().isEmpty()) {
            if (def.parentRequirement() == ParentRequirement.ALL) {
                for (Identifier parentId : def.parents()) {
                    if (!prog.hasAbility(parentId)) {
                        return UnlockResult.MISSING_PARENT;
                    }
                }
            } else {
                // ANY parent: at least one unlocked parent is sufficient
                boolean hasAnyParent = false;
                for (Identifier parentId : def.parents()) {
                    if (prog.hasAbility(parentId)) {
                        hasAnyParent = true;
                        break;
                    }
                }
                if (!hasAnyParent) {
                    return UnlockResult.MISSING_PARENT;
                }
            }
        }

        if (prog.getSkillPoints() < def.cost()) {
            return UnlockResult.NOT_ENOUGH_POINTS;
        }

        return UnlockResult.SUCCESS;
    }

    /**
     * Server-side authoritative unlock of an ability for a player.
     */
    public static UnlockResult unlockAbility(ServerPlayer player, Identifier abilityId) {
        if (player.level().isClientSide()) {
            return UnlockResult.NO_ARCHETYPE;
        }

        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        UnlockResult result = validateUnlock(trans, prog, abilityId);
        if (result != UnlockResult.SUCCESS) {
            return result;
        }

        Identifier archetypeId = trans.getArchetypeId().orElseThrow();
        AbilityDefinition def = SkillRegistry.getSkill(archetypeId, abilityId).orElseThrow();

        // Deduct skill points and unlock ability
        PlayerProgression updated = prog.addSkillPoints(-def.cost()).unlockAbility(abilityId);
        player.setData(ModAttachments.PROGRESSION, updated);

        // Apply updated passive modifiers
        applyPassiveModifiers(player);

        // Synchronize progression to client
        player.syncData(ModAttachments.PROGRESSION);

        return UnlockResult.SUCCESS;
    }

    /**
     * Form-scaled passive attribute bonuses for a werewolf.
     */
    public record PassiveBonuses(double attackDamage, double armor, double armorToughness) {
        public static final PassiveBonuses ZERO = new PassiveBonuses(0.0, 0.0, 0.0);
    }

    /**
     * Pure, testable calculation of form-scaled passive bonuses (Strength I-III, Armor I-III).
     */
    public static PassiveBonuses calculatePassiveBonuses(Identifier form, PlayerProgression prog) {
        boolean isDire = NocturnaConstants.FORM_WEREWOLF_DIRE.equals(form);
        boolean isWolf = NocturnaConstants.FORM_WEREWOLF_WOLF.equals(form);

        double attackDamage = 0.0;
        if (prog.hasAbility(WerewolfSkills.STRENGTH_3)) {
            attackDamage = isDire ? 4.0 : (isWolf ? 3.0 : 1.5);
        } else if (prog.hasAbility(WerewolfSkills.STRENGTH_2)) {
            attackDamage = isDire ? 3.0 : (isWolf ? 2.0 : 1.0);
        } else if (prog.hasAbility(WerewolfSkills.STRENGTH_1)) {
            attackDamage = isDire ? 2.0 : (isWolf ? 1.0 : 0.5);
        }

        double armor = 0.0;
        double armorToughness = 0.0;
        if (prog.hasAbility(WerewolfSkills.ARMOR_3)) {
            armor = isDire ? 9.0 : 0.0;
            armorToughness = isDire ? 8.0 : (isWolf ? 4.0 : 0.0);
        } else if (prog.hasAbility(WerewolfSkills.ARMOR_2)) {
            armor = isDire ? 6.0 : 0.0;
            armorToughness = isDire ? 4.0 : (isWolf ? 2.0 : 0.0);
        } else if (prog.hasAbility(WerewolfSkills.ARMOR_1)) {
            armor = isDire ? 3.0 : 0.0;
            armorToughness = isDire ? 2.0 : (isWolf ? 1.0 : 0.0);
        }

        return new PassiveBonuses(attackDamage, armor, armorToughness);
    }

    public static boolean isBeastlessActive(
            PlayerTransformation trans,
            cz.wolfyr.nocturna.core.attachment.PlayerQuests quests
    ) {
        return trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                && trans.isHuman()
                && quests.getActiveHiddenPassive()
                        .map(cz.wolfyr.nocturna.core.quest.QuestService.PASSIVE_BEASTLESS::equals)
                        .orElse(false);
    }

    /**
     * Pure calculation of the single server-side werewolf passive regeneration heal amount
     * applied every {@link #PASSIVE_REGEN_INTERVAL_TICKS} ticks.
     */
    public static float calculatePassiveRegenAmount(PlayerTransformation trans, PlayerProgression prog) {
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return 0.0F;
        }
        int regenTier = -1;
        if (prog.hasAbility(WerewolfSkills.FASTER_REGENERATION)) {
            regenTier = 1;
        } else if (prog.hasAbility(WerewolfSkills.REGENERATION)) {
            regenTier = 0;
        }
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
            regenTier = (regenTier >= 0) ? regenTier + 1 : 1;
        }
        if (regenTier < 0) {
            return 0.0F;
        }
        if (regenTier >= 2) {
            return 2.0F;
        }
        return (regenTier >= 1) ? 1.5F : 1.0F;
    }

    /**
     * Applies/refreshes passive attribute modifiers for the player's active archetype
     * and clears modifiers from any inactive archetypes.
     */
    public static void applyPassiveModifiers(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        Optional<Identifier> activeArchetype = trans.getArchetypeId();

        for (ArchetypeSkillTree tree : SkillRegistry.getAllTrees()) {
            if (activeArchetype.isPresent() && tree.getArchetypeId().equals(activeArchetype.get())) {
                tree.applyPassiveModifiers(player);
            } else {
                tree.clearPassiveModifiers(player);
            }
        }
    }

    /**
     * Clears archetype-owned modifiers and transient per-player state for a specific archetype tree.
     */
    public static void clearArchetypeState(ServerPlayer player, Identifier archetypeId) {
        if (archetypeId == null) {
            return;
        }
        SkillRegistry.getTree(archetypeId).ifPresent(tree -> tree.clearPassiveModifiers(player));
    }

    /**
     * Clears archetype-owned modifiers and transient per-player state for all registered archetype trees.
     */
    public static void clearAllArchetypeState(ServerPlayer player) {
        for (ArchetypeSkillTree tree : SkillRegistry.getAllTrees()) {
            tree.clearPassiveModifiers(player);
        }
    }

    /**
     * Applies/refreshes form-scaled passive attribute modifiers for a werewolf
     * (strength, armor, armor toughness, and Beastless bonuses in human form).
     */
    public static void applyWerewolfPassiveModifiers(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        var quests = player.getData(ModAttachments.QUESTS);

        PassiveBonuses bonuses = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                ? calculatePassiveBonuses(trans.getActiveFormId(), prog)
                : PassiveBonuses.ZERO;

        applyOrRemoveModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_STRENGTH, bonuses.attackDamage());
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR), MODIFIER_ARMOR, bonuses.armor());
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR_TOUGHNESS), MODIFIER_ARMOR_TOUGHNESS, bonuses.armorToughness());

        boolean beastlessActive = isBeastlessActive(trans, quests);
        applyOrRemoveModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_BEASTLESS_ATTACK, beastlessActive ? BEASTLESS_ATTACK_DAMAGE : 0.0D);
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR), MODIFIER_BEASTLESS_ARMOR, beastlessActive ? BEASTLESS_ARMOR : 0.0D);
        applyTempMultipliedModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), MODIFIER_BEASTLESS_SPEED, beastlessActive ? BEASTLESS_SPEED_MULTIPLIER : 0.0D);

        if (!isCarnageActive(trans, quests)) {
            resetCarnageStacks(player);
        }
        applyFormLevelScale(player, trans, prog);
        applyBestialInstinctsModifiers(player, trans, prog);
    }

    /**
     * Clears all werewolf passive attribute modifiers from a player.
     */
    public static void clearWerewolfPassiveModifiers(ServerPlayer player) {
        applyOrRemoveModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_STRENGTH, 0.0D);
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR), MODIFIER_ARMOR, 0.0D);
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR_TOUGHNESS), MODIFIER_ARMOR_TOUGHNESS, 0.0D);
        applyOrRemoveModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_BEASTLESS_ATTACK, 0.0D);
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR), MODIFIER_BEASTLESS_ARMOR, 0.0D);
        applyTempMultipliedModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), MODIFIER_BEASTLESS_SPEED, 0.0D);
        resetCarnageStacks(player);
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(MODIFIER_FORM_SCALE);
        }
        applyOrRemoveModifier(player.getAttribute(Attributes.STEP_HEIGHT), MODIFIER_BESTIAL_INSTINCTS_STEP, 0.0D);
        applyTempMultipliedModifier(player.getAttribute(Attributes.JUMP_STRENGTH), MODIFIER_BESTIAL_INSTINCTS_JUMP, 0.0D);
        applyOrRemoveModifier(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), MODIFIER_BESTIAL_INSTINCTS_FALL, 0.0D);
        removeBestialRageModifiers(player);
        removeHyperArmorModifiers(player);
        removeSurvivalInstinctModifiers(player);
        removePackSpiritModifiers(player);
    }

    public static final Identifier MODIFIER_HUNTER_CONDITIONING_HEALTH =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_conditioning_health");
    public static final double HUNTER_CONDITIONING_HEALTH_BONUS = 2.0D;
    public static final float HUNTER_POISON_TOLERANCE_MULTIPLIER = 0.5F;

    public static final Identifier MODIFIER_BERSERK_ATTACK_DAMAGE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_berserk_attack_damage");
    public static final int BERSERK_DURATION_TICKS = 200; // 10 seconds
    public static final int BERSERK_COOLDOWN_TICKS = 1200; // 60 seconds
    public static final double BERSERK_ATTACK_BONUS = 0.25D; // +25% capped offensive window
    public static final float BERSERK_EXHAUSTION_COST = 4.0F;

    public static final int BOMBAHAWK_COOLDOWN_TICKS = 300; // 15 seconds
    public static final double BOMBAHAWK_RANGE = 16.0D;
    public static final double BOMBAHAWK_RADIUS = 3.0D;
    public static final float BOMBAHAWK_DAMAGE_CAP = 8.0F;

    // Attack / Light Specialization constants
    public static final Identifier MODIFIER_HUNTER_LIGHT_ATTACK_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_light_weapons_attack_speed");
    public static final Identifier MODIFIER_HUNTER_LIGHT_MOVEMENT_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_light_weapons_movement_speed");
    public static final int HUNTER_CLOAK_COOLDOWN_TICKS = 800; // 40 seconds
    public static final int HUNTER_CLOAK_DURATION_TICKS = 120; // 6 seconds
    public static final int DECOY_COOLDOWN_TICKS = 1000; // 50 seconds
    public static final double DECOY_RADIUS = 5.0D;
    public static final int DECOY_DEBUFF_DURATION_TICKS = 60; // 3 seconds

    // Attack / Marksman Specialization constants
    public static final int MARKER_COOLDOWN_TICKS = 500; // 25 seconds
    public static final int MARKER_DURATION_TICKS = 240; // 12 seconds
    public static final double MARKER_RANGE = 24.0D;
    public static final String KEY_MARKED_BY_UUID = "nocturna_marked_by_uuid";
    public static final String KEY_MARKED_UNTIL = "nocturna_marked_until";

    public static final int PIERCING_SHOT_COOLDOWN_TICKS = 900; // 45 seconds
    public static final int PIERCING_SHOT_WINDOW_TICKS = 200; // 10 seconds
    public static final String KEY_PIERCING_SHOT_ARROW = "nocturna_piercing_shot_arrow";
    public static final String KEY_SHOT_ORIGIN_X = "nocturna_shot_origin_x";
    public static final String KEY_SHOT_ORIGIN_Y = "nocturna_shot_origin_y";
    public static final String KEY_SHOT_ORIGIN_Z = "nocturna_shot_origin_z";

    public static final Identifier MODIFIER_HUNTER_TOUGH_ARMOR =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_tough_armor");
    public static final double HUNTER_TOUGH_ARMOR_PER_PIECE = 1.0D;
    public static final double HUNTER_TOUGH_ARMOR_CAP = 4.0D;

    public static final float HUNTER_BLAST_PADDING_MULTIPLIER = 0.60F; // 40% reduction, never 100% immunity

    public static final Identifier MODIFIER_HUNTER_BRACED_KNOCKBACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_braced_knockback");
    public static final Identifier MODIFIER_HUNTER_BRACED_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_braced_speed");
    public static final double HUNTER_BRACED_KNOCKBACK_BONUS = 0.50D;
    public static final double HUNTER_BRACED_SPEED_PENALTY = -0.15D;

    public static final Identifier MODIFIER_IRON_WILL_KNOCKBACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_iron_will_knockback");
    public static final int IRON_WILL_DURATION_TICKS = 160; // 8 seconds
    public static final int IRON_WILL_COOLDOWN_TICKS = 1200; // 60 seconds
    public static final float IRON_WILL_DAMAGE_MULTIPLIER = 0.65F; // 35% reduction, not invulnerability
    public static final double IRON_WILL_KNOCKBACK_BONUS = 0.50D;

    public static final int ANTIDOTES_BASE_COOLDOWN_TICKS = 400; // 20 seconds
    public static final int FIELD_TRIAGE_BASE_COOLDOWN_TICKS = 500; // 25 seconds
    public static final float FIELD_TRIAGE_BASE_HEAL = 4.0F;
    public static final float FIELD_TRIAGE_FIELD_PREP_BONUS = 2.0F;
    public static final float FIELD_TRIAGE_HEAL_CAP = 6.0F;
    public static final int MASTER_BREW_BASE_COOLDOWN_TICKS = 1200; // 60 seconds
    public static final double MASTER_BREW_RADIUS = 8.0D;
    public static final int MASTER_BREW_MAX_TARGETS = 4;
    public static final int MASTER_BREW_BUFF_DURATION_TICKS = 160; // 8 seconds

    // Support / Trapper Specialization constants
    public static final int TRANSFORMATION_SENSOR_INTERVAL_TICKS = 40;
    public static final double TRANSFORMATION_SENSOR_RADIUS = 20.0D;
    public static final int TRANSFORMATION_SENSOR_GLOW_TICKS = 60; // 3 seconds
    public static final int MINES_COOLDOWN_TICKS = 600; // 30 seconds
    public static final int GAS_TRAP_COOLDOWN_TICKS = 800; // 40 seconds
    public static final int GAS_TRAP_DURATION_TICKS = 120; // 6 seconds
    public static final float GAS_TRAP_RADIUS = 4.0F;
    public static final int GAS_TRAP_EFFECT_TICKS = 80; // 4 seconds, refreshed while in cloud
    public static final String KEY_GAS_TRAP_OWNER_UUID = "nocturna_gas_trap_owner_uuid";
    public static final int BANE_TRAP_COOLDOWN_TICKS = 1100; // 55 seconds
    public static final int BANE_TRAP_SLOW_TICKS = 80; // 4 seconds (Slowness IV)

    // Defense / Defender Specialization constants
    public static final Identifier MODIFIER_HUNTER_WATCHFUL_GUARD_KNOCKBACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_watchful_guard_knockback");
    public static final int COVERING_GUARD_COOLDOWN_TICKS = 600; // 30 seconds
    public static final int COVERING_GUARD_DURATION_TICKS = 120; // 6 seconds
    public static final double COVERING_GUARD_RADIUS = 8.0D;
    public static final int COVERING_GUARD_MAX_TARGETS = 4;
    public static final int INTERPOSE_COOLDOWN_TICKS = 800; // 40 seconds
    public static final double INTERPOSE_RADIUS = 8.0D;
    public static final int INTERPOSE_BUFF_DURATION_TICKS = 100; // 5 seconds
    public static final int SANCTUARY_COOLDOWN_TICKS = 1200; // 60 seconds
    public static final int SANCTUARY_DURATION_TICKS = 160; // 8 seconds
    public static final double SANCTUARY_RADIUS = 6.0D;
    public static final int SANCTUARY_PULSE_INTERVAL_TICKS = 20; // 1 second
    public static final int SANCTUARY_AURA_EFFECT_TICKS = 40; // 2 seconds, refreshed each pulse

    /**
     * Applies or removes hunter-owned passive attribute modifiers for a player.
     */
    public static void applyHunterPassiveModifiers(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        boolean isHunter = trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        boolean conditioningActive = isHunter && prog.hasAbility(HunterSkills.CONDITIONING);
        applyOrRemoveModifier(
                player.getAttribute(Attributes.MAX_HEALTH),
                MODIFIER_HUNTER_CONDITIONING_HEALTH,
                conditioningActive ? HUNTER_CONDITIONING_HEALTH_BONUS : 0.0D
        );

        boolean toughActive = isHunter && prog.hasAbility(HunterSkills.TOUGH);
        int equippedArmorPieces = countEquippedArmorPieces(player);
        applyOrRemoveModifier(
                player.getAttribute(Attributes.ARMOR),
                MODIFIER_HUNTER_TOUGH_ARMOR,
                computeToughArmorBonus(equippedArmorPieces, toughActive)
        );

        boolean lightWeaponsActive = isHunter
                && prog.hasAbility(HunterSkills.LIGHT_WEAPONS)
                && isHoldingLightHunterWeapon(player);
        applyTempMultipliedModifier(
                player.getAttribute(Attributes.ATTACK_SPEED),
                MODIFIER_HUNTER_LIGHT_ATTACK_SPEED,
                lightWeaponsActive ? cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.LIGHT_WEAPONS_ATTACK_SPEED_BONUS : 0.0D
        );
        applyTempMultipliedModifier(
                player.getAttribute(Attributes.MOVEMENT_SPEED),
                MODIFIER_HUNTER_LIGHT_MOVEMENT_SPEED,
                lightWeaponsActive ? cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.LIGHT_WEAPONS_MOVEMENT_SPEED_BONUS : 0.0D
        );

        boolean watchfulGuardActive = isHunter && prog.hasAbility(HunterSkills.WATCHFUL_GUARD);
        applyOrRemoveModifier(
                player.getAttribute(Attributes.KNOCKBACK_RESISTANCE),
                MODIFIER_HUNTER_WATCHFUL_GUARD_KNOCKBACK,
                watchfulGuardActive ? cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.WATCHFUL_GUARD_KNOCKBACK_BONUS : 0.0D
        );
    }

    /**
     * Clears all hunter-owned passive and active attribute modifiers from a player.
     * Ensures clean removal on exit, respec, logout, respawn, and death.
     */
    public static void clearHunterPassiveModifiers(ServerPlayer player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.removeModifier(MODIFIER_HUNTER_CONDITIONING_HEALTH);
        }
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(MODIFIER_HUNTER_TOUGH_ARMOR);
        }
        AttributeInstance knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null) {
            knockback.removeModifier(MODIFIER_HUNTER_WATCHFUL_GUARD_KNOCKBACK);
        }
        removeLightWeaponsModifiers(player);
        removeBracedStanceModifiers(player);
        removeIronWillModifiers(player);
        removeBerserkModifiers(player);
    }

    public static void removeLightWeaponsModifiers(LivingEntity entity) {
        AttributeInstance attackSpeed = entity.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeed != null) {
            attackSpeed.removeModifier(MODIFIER_HUNTER_LIGHT_ATTACK_SPEED);
        }
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_HUNTER_LIGHT_MOVEMENT_SPEED);
        }
    }

    public static boolean isHoldingLightHunterWeapon(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        var stack = entity.getMainHandItem();
        if (stack.isEmpty()) {
            return false;
        }
        var item = stack.getItem();
        return item instanceof cz.wolfyr.nocturna.core.item.DaggerItem
                || item == cz.wolfyr.nocturna.core.item.ModItems.IRON_FIST_BOXER.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.SILVER_FIST_BOXER.get();
    }

    public static void tickHunterPassiveEffects(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        boolean isHunter = trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER);

        // Refresh equipment-dependent Tough armor bonus
        boolean toughActive = isHunter && prog.hasAbility(HunterSkills.TOUGH);
        applyOrRemoveModifier(
                player.getAttribute(Attributes.ARMOR),
                MODIFIER_HUNTER_TOUGH_ARMOR,
                computeToughArmorBonus(countEquippedArmorPieces(player), toughActive)
        );

        // Refresh Light Weapons passive bonus while holding DaggerItem or Fist Boxer
        boolean lightWeaponsActive = isHunter
                && prog.hasAbility(HunterSkills.LIGHT_WEAPONS)
                && isHoldingLightHunterWeapon(player);
        applyTempMultipliedModifier(
                player.getAttribute(Attributes.ATTACK_SPEED),
                MODIFIER_HUNTER_LIGHT_ATTACK_SPEED,
                lightWeaponsActive ? cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.LIGHT_WEAPONS_ATTACK_SPEED_BONUS : 0.0D
        );
        applyTempMultipliedModifier(
                player.getAttribute(Attributes.MOVEMENT_SPEED),
                MODIFIER_HUNTER_LIGHT_MOVEMENT_SPEED,
                lightWeaponsActive ? cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.LIGHT_WEAPONS_MOVEMENT_SPEED_BONUS : 0.0D
        );

        // Braced Stance (D05): active only while crouching/sneaking and not sprinting
        boolean braced = isBracedStanceActive(
                isHunter,
                prog.hasAbility(HunterSkills.BRACED_STANCE),
                player.isCrouching(),
                player.isSprinting()
        );
        applyOrRemoveModifier(
                player.getAttribute(Attributes.KNOCKBACK_RESISTANCE),
                MODIFIER_HUNTER_BRACED_KNOCKBACK,
                braced ? HUNTER_BRACED_KNOCKBACK_BONUS : 0.0D
        );
        applyTempMultipliedModifier(
                player.getAttribute(Attributes.MOVEMENT_SPEED),
                MODIFIER_HUNTER_BRACED_SPEED,
                braced ? HUNTER_BRACED_SPEED_PENALTY : 0.0D
        );

        // Transformation Sensor (T3 Trapper): rate-limited scan every 40 ticks for nearby supernatural entities
        if (isHunter
                && prog.hasAbility(HunterSkills.TRANSFORMATION_SENSOR)
                && player.tickCount % TRANSFORMATION_SENSOR_INTERVAL_TICKS == 0
                && player.level() instanceof ServerLevel serverLevel) {
            tickTransformationSensor(player, serverLevel);
        }

        // Sanctuary (T6 Defender): consecrated ward aura pulsing every 20 ticks while active
        if (isHunter
                && prog.getCooldown(HunterSkills.SANCTUARY_TIMER) > 0
                && player.tickCount % SANCTUARY_PULSE_INTERVAL_TICKS == 0
                && player.level() instanceof ServerLevel serverLevel) {
            pulseSanctuaryAura(player, serverLevel);
        }
    }

    public static boolean hasShieldOrArmor(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof net.minecraft.world.item.ShieldItem
                || player.getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem) {
            return true;
        }
        return countEquippedArmorPieces(player) > 0;
    }

    public static boolean isSupernaturalEntity(LivingEntity entity) {
        return cz.wolfyr.nocturna.core.combat.SilverCombatRules.isSilverSensitive(entity);
    }

    public static boolean isEligibleDefenderAlly(ServerPlayer caster, LivingEntity candidate) {
        if (candidate == null || candidate == caster || !candidate.isAlive() || candidate.isSpectator()) {
            return false;
        }
        if (caster.getTeam() != null && caster.getTeam().equals(candidate.getTeam())) {
            return true;
        }
        if (candidate instanceof net.minecraft.world.entity.npc.villager.Villager) {
            return true;
        }
        if (candidate instanceof cz.wolfyr.nocturna.hunters.entity.HunterEntity hunterNpc
                && hunterNpc.getTarget() != caster) {
            return true;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return caster.getUUID().equals(tamable.getOwnerReference() != null ? tamable.getOwnerReference().getUUID() : null);
        }
        return false;
    }

    private static void tickTransformationSensor(ServerPlayer player, ServerLevel serverLevel) {
        AABB box = player.getBoundingBox().inflate(TRANSFORMATION_SENSOR_RADIUS);
        double maxDistSq = TRANSFORMATION_SENSOR_RADIUS * TRANSFORMATION_SENSOR_RADIUS;
        List<LivingEntity> detected = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && player.distanceToSqr(e) <= maxDistSq
                        && isSupernaturalEntity(e));
        if (detected.isEmpty()) {
            return;
        }
        for (LivingEntity target : detected) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, TRANSFORMATION_SENSOR_GLOW_TICKS, 0, false, false, true));
        }
        player.sendSystemMessage(
                Component.translatable("message.nocturna.transformation_sensor_detected", detected.size()),
                true
        );
    }

    /**
     * Mines (T4 Trapper): deploys a non-griefing tactical hunter mine burst/snare at the Hunter's position,
     * dealing capped damage and knocking up nearby hostile mobs within 4 blocks with zero block destruction.
     */
    public static void applyMines(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        double radius = cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.MINES_RADIUS;
        Vec3 origin = player.position();

        serverLevel.sendParticles(ParticleTypes.EXPLOSION, origin.x, origin.y + 0.3D, origin.z, 4, 0.5D, 0.2D, 0.5D, 0.0D);
        serverLevel.sendParticles(ParticleTypes.SMOKE, origin.x, origin.y + 0.4D, origin.z, 18, 0.9D, 0.3D, 0.9D, 0.04D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85F, 1.2F);

        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && e instanceof net.minecraft.world.entity.monster.Enemy
                        && !isEligibleDefenderAlly(player, e))) {
            double dist = Math.sqrt(target.distanceToSqr(origin));
            if (dist <= radius) {
                float damage = cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.computeMinesDamage(dist);
                if (damage > 0.0F) {
                    target.hurtServer(serverLevel, player.damageSources().playerAttack(player), damage);
                }
                Vec3 away = target.position().subtract(origin);
                Vec3 horiz = new Vec3(away.x, 0.0D, away.z);
                if (horiz.lengthSqr() > 1e-4) {
                    horiz = horiz.normalize().scale(0.35D);
                } else {
                    horiz = Vec3.ZERO;
                }
                target.push(horiz.x, cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.MINES_KNOCKUP_Y, horiz.z);
                target.hurtMarked = true;
            }
        }

        PlayerProgression updated = prog.setCooldown(HunterSkills.MINES, MINES_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.mines_activated"), true);
    }

    /**
     * Gas Trap (T5 Trapper): spawns a lingering alchemical AreaEffectCloud (6s, 4.0-block radius)
     * that applies Weakness + Slowness + Poison only to hostile mobs entering the cloud.
     */
    public static void applyGasTrap(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        net.minecraft.world.entity.AreaEffectCloud cloud = new net.minecraft.world.entity.AreaEffectCloud(
                serverLevel, player.getX(), player.getY() + 0.1D, player.getZ());
        cloud.setOwner(player);
        cloud.setRadius(GAS_TRAP_RADIUS);
        cloud.setRadiusOnUse(0.0F);
        cloud.setWaitTime(0);
        cloud.setDuration(GAS_TRAP_DURATION_TICKS);
        cloud.setCustomParticle(ParticleTypes.SNEEZE);
        cloud.getPersistentData().putString(KEY_GAS_TRAP_OWNER_UUID, player.getUUID().toString());
        serverLevel.addFreshEntity(cloud);

        tickGasTrapCloud(cloud);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 0.9F, 0.95F);

        PlayerProgression updated = prog.setCooldown(HunterSkills.GAS_TRAP, GAS_TRAP_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.gas_trap_activated"), true);
    }

    /**
     * Server-authoritative hostile-only effect pulse for a Hunter's Gas Trap AreaEffectCloud.
     * Never harms the owning Hunter or eligible allies.
     */
    public static void tickGasTrapCloud(net.minecraft.world.entity.AreaEffectCloud cloud) {
        if (!(cloud.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        String ownerStr = cloud.getPersistentData().getStringOr(KEY_GAS_TRAP_OWNER_UUID, "");
        if (ownerStr.isEmpty()) {
            return;
        }
        ServerPlayer owner = null;
        try {
            var ownerEntity = serverLevel.getEntity(java.util.UUID.fromString(ownerStr));
            if (ownerEntity instanceof ServerPlayer sp) {
                owner = sp;
            }
        } catch (IllegalArgumentException ignored) {
        }

        double radius = Math.max(0.5D, cloud.getRadius());
        AABB box = cloud.getBoundingBox().inflate(radius, 1.5D, radius);
        final ServerPlayer finalOwner = owner;
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.isSpectator()
                        && e != finalOwner
                        && e instanceof net.minecraft.world.entity.monster.Enemy
                        && (finalOwner == null || !isEligibleDefenderAlly(finalOwner, e)))) {
            double dx = target.getX() - cloud.getX();
            double dz = target.getZ() - cloud.getZ();
            if (dx * dx + dz * dz <= radius * radius) {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, GAS_TRAP_EFFECT_TICKS, 0, false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, GAS_TRAP_EFFECT_TICKS, 1, false, true, true));
                target.addEffect(new MobEffectInstance(MobEffects.POISON, GAS_TRAP_EFFECT_TICKS, 0, false, true, true));
            }
        }
    }

    /**
     * Bane Trap (T6 Trapper Capstone): deploys a silver-infused snare burst (5.0-block radius)
     * that heavily slows (Slowness IV, 4s) and deals capped silver-sensitive bonus damage to hostile/supernatural targets.
     */
    public static void applyBaneTrap(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        double radius = cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.BANE_TRAP_RADIUS;
        Vec3 origin = player.position();

        serverLevel.sendParticles(ParticleTypes.CRIT, origin.x, origin.y + 0.5D, origin.z, 24, 1.4D, 0.4D, 1.4D, 0.1D);
        serverLevel.sendParticles(ParticleTypes.END_ROD, origin.x, origin.y + 0.4D, origin.z, 18, 1.6D, 0.3D, 1.6D, 0.03D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 1.0F, 0.9F);

        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && (e instanceof net.minecraft.world.entity.monster.Enemy || isSupernaturalEntity(e))
                        && !isEligibleDefenderAlly(player, e))) {
            if (target.distanceToSqr(origin) <= radius * radius) {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, BANE_TRAP_SLOW_TICKS, 3, false, true, true));
                float damage = cz.wolfyr.nocturna.core.combat.HunterSpecializationRules.computeBaneTrapDamage(
                        isSupernaturalEntity(target));
                target.hurtServer(serverLevel, player.damageSources().playerAttack(player), damage);
            }
        }

        PlayerProgression updated = prog.setCooldown(HunterSkills.BANE_TRAP, BANE_TRAP_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.bane_trap_activated"), true);
    }

    /**
     * Covering Guard (T4 Defender): grants Absorption I + Resistance I (6s) to up to 4 eligible nearby allies within 8 blocks.
     */
    public static void applyCoveringGuard(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        AABB box = player.getBoundingBox().inflate(COVERING_GUARD_RADIUS);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> isEligibleDefenderAlly(player, e));
        candidates.sort(Comparator.comparingDouble(player::distanceToSqr));

        int protectedCount = 0;
        for (LivingEntity ally : candidates) {
            if (protectedCount >= COVERING_GUARD_MAX_TARGETS) {
                break;
            }
            if (player.distanceToSqr(ally) <= COVERING_GUARD_RADIUS * COVERING_GUARD_RADIUS) {
                ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, COVERING_GUARD_DURATION_TICKS, 0, false, true, true));
                ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, COVERING_GUARD_DURATION_TICKS, 0, false, true, true));
                serverLevel.sendParticles(ParticleTypes.END_ROD, ally.getX(), ally.getY() + 1.0D, ally.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.02D);
                protectedCount++;
            }
        }

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.15F);

        PlayerProgression updated = prog.setCooldown(HunterSkills.COVERING_GUARD, COVERING_GUARD_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.covering_guard_activated", protectedCount), true);
    }

    /**
     * Interpose (T5 Defender): taunts hostile mobs within 8 blocks (setting their target to the Hunter)
     * and grants the Hunter a 5s Resistance I + Absorption II guard window.
     */
    public static void applyInterpose(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        AABB box = player.getBoundingBox().inflate(INTERPOSE_RADIUS);
        for (net.minecraft.world.entity.Mob mob : serverLevel.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box,
                m -> m.isAlive() && !m.isSpectator()
                        && m instanceof net.minecraft.world.entity.monster.Enemy
                        && !isEligibleDefenderAlly(player, m))) {
            if (player.distanceToSqr(mob) <= INTERPOSE_RADIUS * INTERPOSE_RADIUS) {
                mob.setTarget(player);
            }
        }

        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, INTERPOSE_BUFF_DURATION_TICKS, 0, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, INTERPOSE_BUFF_DURATION_TICKS, 1, false, true, true));
        serverLevel.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0D, player.getZ(), 16, 0.6D, 0.5D, 0.6D, 0.05D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 0.9F, 1.0F);

        PlayerProgression updated = prog.setCooldown(HunterSkills.INTERPOSE, INTERPOSE_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.interpose_activated"), true);
    }

    /**
     * Sanctuary (T6 Defender Capstone): activates an 8s consecrated ward aura (6.0-block radius)
     * granting Resistance I + Regeneration I to self and eligible nearby allies while slowing hostile/supernatural foes.
     */
    public static void applySanctuary(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        pulseSanctuaryAura(player, serverLevel);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.15F);

        PlayerProgression updated = prog
                .setCooldown(HunterSkills.SANCTUARY, SANCTUARY_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.SANCTUARY_TIMER, SANCTUARY_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.sanctuary_activated"), true);
    }

    private static void pulseSanctuaryAura(ServerPlayer player, ServerLevel serverLevel) {
        // Consecrated ward particle ring
        int points = 24;
        for (int i = 0; i < points; i++) {
            double angle = (2.0D * Math.PI * i) / points;
            double px = player.getX() + Math.cos(angle) * SANCTUARY_RADIUS;
            double pz = player.getZ() + Math.sin(angle) * SANCTUARY_RADIUS;
            serverLevel.sendParticles(ParticleTypes.END_ROD, px, player.getY() + 0.2D, pz, 1, 0.02D, 0.05D, 0.02D, 0.0D);
        }

        // Self buffs
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, SANCTUARY_AURA_EFFECT_TICKS, 0, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SANCTUARY_AURA_EFFECT_TICKS, 0, false, true, true));

        AABB box = player.getBoundingBox().inflate(SANCTUARY_RADIUS);
        double maxDistSq = SANCTUARY_RADIUS * SANCTUARY_RADIUS;
        for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator() && player.distanceToSqr(e) <= maxDistSq)) {
            if (isEligibleDefenderAlly(player, entity)) {
                entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, SANCTUARY_AURA_EFFECT_TICKS, 0, false, true, true));
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SANCTUARY_AURA_EFFECT_TICKS, 0, false, true, true));
            } else if (entity instanceof net.minecraft.world.entity.monster.Enemy || isSupernaturalEntity(entity)) {
                entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SANCTUARY_AURA_EFFECT_TICKS, 1, false, true, true));
            }
        }
    }

    public static double computeToughArmorBonus(int equippedArmorPieces, boolean hasTough) {
        if (!hasTough || equippedArmorPieces <= 0) {
            return 0.0D;
        }
        return Math.min(HUNTER_TOUGH_ARMOR_CAP, equippedArmorPieces * HUNTER_TOUGH_ARMOR_PER_PIECE);
    }

    private static int countEquippedArmorPieces(ServerPlayer player) {
        int count = 0;
        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET
        }) {
            if (!player.getItemBySlot(slot).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public static float applyHunterBlastPadding(float damage, boolean hasBlastPadding) {
        if (damage <= 0.0F || !hasBlastPadding) {
            return damage;
        }
        return damage * HUNTER_BLAST_PADDING_MULTIPLIER;
    }

    public static boolean isBracedStanceActive(boolean isHunter, boolean hasBracedStance, boolean isCrouching, boolean isSprinting) {
        return isHunter && hasBracedStance && isCrouching && !isSprinting;
    }

    public static float applyIronWillDamageReduction(float damage, boolean ironWillActive) {
        if (damage <= 0.0F || !ironWillActive) {
            return damage;
        }
        return damage * IRON_WILL_DAMAGE_MULTIPLIER;
    }

    public static void applyIronWill(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        removeIronWillModifiers(player);
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.addTransientModifier(new AttributeModifier(
                    MODIFIER_IRON_WILL_KNOCKBACK,
                    IRON_WILL_KNOCKBACK_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        PlayerProgression updated = prog
                .setCooldown(HunterSkills.IRON_WILL, IRON_WILL_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.IRON_WILL_TIMER, IRON_WILL_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.iron_will_activated"), true);
    }

    public static void removeBracedStanceModifiers(LivingEntity entity) {
        AttributeInstance kb = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(MODIFIER_HUNTER_BRACED_KNOCKBACK);
        }
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_HUNTER_BRACED_SPEED);
        }
    }

    public static void removeIronWillModifiers(LivingEntity entity) {
        AttributeInstance kb = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(MODIFIER_IRON_WILL_KNOCKBACK);
        }
    }

    public static int computeAlchemistCooldown(int baseCooldownTicks, boolean hasEfficientBrewing) {
        if (!hasEfficientBrewing) {
            return baseCooldownTicks;
        }
        return Math.max(20, (int) Math.round(baseCooldownTicks * 0.80D));
    }

    public static float computeFieldTriageHeal(boolean hasFieldPreparation) {
        float heal = FIELD_TRIAGE_BASE_HEAL + (hasFieldPreparation ? FIELD_TRIAGE_FIELD_PREP_BONUS : 0.0F);
        return Math.min(FIELD_TRIAGE_HEAL_CAP, heal);
    }

    /**
     * Antidotes (S08): cleanses targeted negative status effects from self.
     */
    public static void applyAntidotes(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.NAUSEA);
        player.removeEffect(MobEffects.WEAKNESS);

        int cd = computeAlchemistCooldown(ANTIDOTES_BASE_COOLDOWN_TICKS, prog.hasAbility(HunterSkills.EFFICIENT_BREWING));
        player.setData(ModAttachments.PROGRESSION, prog.setCooldown(HunterSkills.ANTIDOTES, cd));
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.antidotes_activated"), true);
    }

    /**
     * Field Triage (S09): bounded emergency heal + bleeding cure, synergizing with Field Preparation.
     */
    public static void applyFieldTriage(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        float heal = computeFieldTriageHeal(prog.hasAbility(HunterSkills.FIELD_PREPARATION));
        player.heal(heal);
        player.removeEffect(cz.wolfyr.nocturna.core.effect.ModMobEffects.BLEEDING);

        int cd = computeAlchemistCooldown(FIELD_TRIAGE_BASE_COOLDOWN_TICKS, prog.hasAbility(HunterSkills.EFFICIENT_BREWING));
        player.setData(ModAttachments.PROGRESSION, prog.setCooldown(HunterSkills.FIELD_TRIAGE, cd));
        player.syncData(ModAttachments.PROGRESSION);
        cz.wolfyr.nocturna.core.quest.QuestService.incrementProgress(
                player, cz.wolfyr.nocturna.hunters.quest.HunterQuests.FIELD_MEDIC, 1);
        player.sendSystemMessage(Component.translatable("message.nocturna.field_triage_activated"), true);
    }

    /**
     * Master Brew (S10): Alchemist capstone applying bounded restorative/supportive buffs
     * to self and eligible nearby allies (same scoreboard team or owned tamed entities).
     */
    public static void applyMasterBrew(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        applyMasterBrewToEntity(player);

        AABB box = player.getBoundingBox().inflate(MASTER_BREW_RADIUS);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator() && isEligibleMasterBrewAlly(player, e));
        candidates.sort(Comparator.comparingDouble(player::distanceToSqr));

        int count = 0;
        for (LivingEntity ally : candidates) {
            if (count >= MASTER_BREW_MAX_TARGETS) {
                break;
            }
            if (player.distanceToSqr(ally) <= MASTER_BREW_RADIUS * MASTER_BREW_RADIUS) {
                applyMasterBrewToEntity(ally);
                count++;
            }
        }

        int cd = computeAlchemistCooldown(MASTER_BREW_BASE_COOLDOWN_TICKS, prog.hasAbility(HunterSkills.EFFICIENT_BREWING));
        player.setData(ModAttachments.PROGRESSION, prog.setCooldown(HunterSkills.MASTER_BREW, cd));
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.master_brew_activated"), true);
    }

    private static void applyMasterBrewToEntity(LivingEntity entity) {
        entity.removeEffect(MobEffects.POISON);
        entity.removeEffect(MobEffects.WITHER);
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, MASTER_BREW_BUFF_DURATION_TICKS, 0, false, true, true));
        entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, MASTER_BREW_BUFF_DURATION_TICKS, 0, false, true, true));
    }

    private static boolean isEligibleMasterBrewAlly(ServerPlayer caster, LivingEntity candidate) {
        if (caster.getTeam() != null && caster.getTeam().equals(candidate.getTeam())) {
            return true;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return caster.getUUID().equals(tamable.getOwnerReference() != null ? tamable.getOwnerReference().getUUID() : null);
        }
        return false;
    }

    /**
     * Bombahawk (A05): server-authoritative short-range contact-explosive impact.
     * Terrain/block damage is OFF by default; AoE damage is capped.
     */
    public static void applyBombahawk(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eyePos.add(look.scale(BOMBAHAWK_RANGE));

        BlockHitResult blockHit = serverLevel.clip(new ClipContext(
                eyePos,
                maxEnd,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        Vec3 impactPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        // Check for closer living entity along the ray
        AABB rayBox = player.getBoundingBox().expandTowards(look.scale(BOMBAHAWK_RANGE)).inflate(1.0D);
        double closestDistSq = eyePos.distanceToSqr(impactPos);
        for (LivingEntity candidate : serverLevel.getEntitiesOfClass(LivingEntity.class, rayBox,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            var hit = candidate.getBoundingBox().inflate(0.3D).clip(eyePos, impactPos);
            if (hit.isPresent()) {
                double distSq = eyePos.distanceToSqr(hit.get());
                if (distSq < closestDistSq) {
                    closestDistSq = distSq;
                    impactPos = hit.get();
                }
            }
        }

        // Visual/audio explosion with terrain damage OFF
        serverLevel.explode(
                player,
                impactPos.x,
                impactPos.y,
                impactPos.z,
                0.0F,
                false,
                net.minecraft.world.level.Level.ExplosionInteraction.NONE
        );
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, impactPos.x, impactPos.y, impactPos.z, 3, 0.25D, 0.25D, 0.25D, 0.0D);
        serverLevel.playSound(null, BlockPos.containing(impactPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 1.1F);

        AABB aoeBox = new AABB(impactPos, impactPos).inflate(BOMBAHAWK_RADIUS);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, aoeBox,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            double dist = Math.sqrt(target.distanceToSqr(impactPos));
            if (dist <= BOMBAHAWK_RADIUS) {
                float falloff = (float) Math.max(0.25D, 1.0D - (dist / (BOMBAHAWK_RADIUS + 0.5D)));
                float damage = Math.min(BOMBAHAWK_DAMAGE_CAP, BOMBAHAWK_DAMAGE_CAP * falloff);
                target.hurtServer(serverLevel, player.damageSources().playerAttack(player), damage);
            }
        }

        PlayerProgression updated = prog.setCooldown(HunterSkills.BOMBAHAWK, BOMBAHAWK_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.bombahawk_activated"), true);
    }

    /**
     * Berserk (A06): Heavy capstone offensive window with explicit hunger/exhaustion tradeoff.
     */
    public static void applyBerserk(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        applyBerserkModifiers(player);

        player.causeFoodExhaustion(BERSERK_EXHAUSTION_COST);
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, BERSERK_DURATION_TICKS, 1, false, true, true));

        PlayerProgression updated = prog
                .setCooldown(HunterSkills.BERSERK, BERSERK_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.BERSERK_TIMER, BERSERK_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        player.sendSystemMessage(Component.translatable("message.nocturna.berserk_activated"), true);
    }

    public static void applyBerserkModifiers(LivingEntity entity) {
        removeBerserkModifiers(entity);
        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.addTransientModifier(new AttributeModifier(
                    MODIFIER_BERSERK_ATTACK_DAMAGE,
                    BERSERK_ATTACK_BONUS,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    public static void removeBerserkModifiers(LivingEntity entity) {
        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(MODIFIER_BERSERK_ATTACK_DAMAGE);
        }
    }

    /**
     * Hunter Cloak (T5 Light): grants 6s Invisibility + Speed I for ambush/repositioning.
     * Breaks immediately when the Hunter attacks.
     */
    public static void applyHunterCloak(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, HUNTER_CLOAK_DURATION_TICKS, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, HUNTER_CLOAK_DURATION_TICKS, 0, false, false, true));

        serverLevel.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0D, player.getZ(), 14, 0.35D, 0.45D, 0.35D, 0.02D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 1.2F);

        PlayerProgression updated = prog
                .setCooldown(HunterSkills.HUNTER_CLOAK, HUNTER_CLOAK_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.HUNTER_CLOAK_TIMER, HUNTER_CLOAK_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.hunter_cloak_activated"), true);
    }

    /**
     * Immediately breaks Hunter Cloak when the Hunter attacks.
     */
    public static void breakHunterCloak(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (prog.getCooldown(HunterSkills.HUNTER_CLOAK_TIMER) <= 0) {
            return;
        }
        player.removeEffect(MobEffects.INVISIBILITY);
        player.removeEffect(MobEffects.SPEED);
        player.setData(ModAttachments.PROGRESSION, prog.setCooldown(HunterSkills.HUNTER_CLOAK_TIMER, 0));
        player.syncData(ModAttachments.PROGRESSION);
    }

    /**
     * Decoy (T6 Light Capstone): deploys a tactical smoke/flash burst at the Hunter's position,
     * briefly blinds/slows nearby hostile mobs within 5 blocks for 3s, and grants a short backward dash.
     */
    public static void applyDecoy(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.8D, player.getZ(), 24, 0.9D, 0.5D, 0.9D, 0.03D);
        serverLevel.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0D, player.getZ(), 20, 0.8D, 0.5D, 0.8D, 0.05D);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.9F, 1.3F);

        AABB box = player.getBoundingBox().inflate(DECOY_RADIUS);
        for (LivingEntity mob : serverLevel.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator() && e instanceof net.minecraft.world.entity.monster.Enemy)) {
            if (player.distanceToSqr(mob) <= DECOY_RADIUS * DECOY_RADIUS) {
                mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DECOY_DEBUFF_DURATION_TICKS, 0, false, true, true));
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DECOY_DEBUFF_DURATION_TICKS, 1, false, true, true));
            }
        }

        // Short backward evasive dash impulse
        Vec3 look = player.getLookAngle();
        Vec3 horizBack = new Vec3(-look.x, 0.0D, -look.z);
        if (horizBack.lengthSqr() > 1e-4) {
            horizBack = horizBack.normalize().scale(0.85D);
            player.push(horizBack.x, 0.25D, horizBack.z);
            player.hurtMarked = true;
        }

        PlayerProgression updated = prog.setCooldown(HunterSkills.DECOY, DECOY_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.decoy_activated"), true);
    }

    /**
     * Marker (T5 Marksman): marks the targeted/nearest hostile entity in front (up to 24 blocks)
     * with Glowing for 12s, causing it to take +15% bonus damage from the Hunter while marked.
     */
    public static void applyMarker(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(MARKER_RANGE)).inflate(4.0D);
        LivingEntity bestTarget = null;
        double bestScore = Double.MAX_VALUE;

        for (LivingEntity candidate : serverLevel.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive() && !e.isSpectator() && e instanceof net.minecraft.world.entity.monster.Enemy)) {
            Vec3 toTarget = candidate.getEyePosition().subtract(eyePos);
            double dist = toTarget.length();
            if (dist < 0.1D || dist > MARKER_RANGE) {
                continue;
            }
            double dot = toTarget.scale(1.0D / dist).dot(look);
            if (dot < 0.70D) {
                continue;
            }
            if (!player.hasLineOfSight(candidate)) {
                continue;
            }
            // Prefer targets closest to crosshair, breaking ties by distance
            double score = (1.0D - dot) * 20.0D + dist * 0.25D;
            if (score < bestScore) {
                bestScore = score;
                bestTarget = candidate;
            }
        }

        if (bestTarget == null) {
            player.sendSystemMessage(Component.translatable("message.nocturna.marker_no_target"), true);
            return;
        }

        bestTarget.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARKER_DURATION_TICKS, 0, false, true, true));
        bestTarget.getPersistentData().putString(KEY_MARKED_BY_UUID, player.getUUID().toString());
        bestTarget.getPersistentData().putLong(KEY_MARKED_UNTIL, serverLevel.getGameTime() + MARKER_DURATION_TICKS);

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.8F, 1.4F);

        PlayerProgression updated = prog.setCooldown(HunterSkills.MARKER, MARKER_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.marker_activated"), true);
    }

    /**
     * Piercing Shot (T6 Marksman Capstone): empowers the Hunter's next ranged shot within 10s
     * with high velocity, silver-infused piercing bonus damage (capped at +6.0F), and armor-piercing feel.
     */
    public static void applyPiercingShot(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 0.9F, 1.3F);

        PlayerProgression updated = prog
                .setCooldown(HunterSkills.PIERCING_SHOT, PIERCING_SHOT_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.PIERCING_SHOT_TIMER, PIERCING_SHOT_WINDOW_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);
        player.sendSystemMessage(Component.translatable("message.nocturna.piercing_shot_activated"), true);
    }

    /**
     * Applies partial poison damage reduction for Hunter's Poison Tolerance (D02).
     * Reduces incoming poison damage by 50% (never universal immunity).
     */
    public static float applyHunterPoisonTolerance(float damage, boolean hasPoisonTolerance) {
        if (damage <= 0.0F || !hasPoisonTolerance) {
            return damage;
        }
        return damage * HUNTER_POISON_TOLERANCE_MULTIPLIER;
    }

    private static void applyBestialInstinctsModifiers(ServerPlayer player, PlayerTransformation trans, PlayerProgression prog) {
        boolean isBeastForm = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                && (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF) || trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE));
        boolean active = isBeastForm && prog.hasAbility(WerewolfSkills.BESTIAL_INSTINCTS);

        applyOrRemoveModifier(player.getAttribute(Attributes.STEP_HEIGHT), MODIFIER_BESTIAL_INSTINCTS_STEP, active ? 0.5 : 0.0);
        applyTempMultipliedModifier(player.getAttribute(Attributes.JUMP_STRENGTH), MODIFIER_BESTIAL_INSTINCTS_JUMP, active ? 0.12 : 0.0);
        applyOrRemoveModifier(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), MODIFIER_BESTIAL_INSTINCTS_FALL, active ? 3.0 : 0.0);
    }

    private static void applyFormLevelScale(ServerPlayer player, PlayerTransformation trans, PlayerProgression prog) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr == null) {
            return;
        }
        scaleAttr.removeModifier(MODIFIER_FORM_SCALE);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }
        Identifier form = trans.getActiveFormId();
        boolean isBeastForm = NocturnaConstants.FORM_WEREWOLF_WOLF.equals(form)
                || NocturnaConstants.FORM_WEREWOLF_DIRE.equals(form);
        if (!isBeastForm) {
            return;
        }
        double progress = Math.clamp((prog.getLevel() - 1) / 9.0D, 0.0D, 1.0D);
        double scaleOffset = -0.04D + progress * 0.14D; // 0.96x at Lv 1 -> 1.10x at Lv 10
        if (Math.abs(scaleOffset) > 1e-6) {
            scaleAttr.addTransientModifier(new AttributeModifier(
                    MODIFIER_FORM_SCALE,
                    scaleOffset,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    private static void applyOrRemoveModifier(AttributeInstance attr, Identifier modifierId, double amount) {
        if (attr == null) {
            return;
        }
        attr.removeModifier(modifierId);
        if (amount > 0.0) {
            attr.addTransientModifier(new AttributeModifier(
                    modifierId,
                    amount,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    /**
     * Periodic passive tick logic delegated to the player's active archetype skill tree.
     */
    public static void tickPassiveEffects(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        trans.getArchetypeId()
                .flatMap(SkillRegistry::getTree)
                .ifPresent(tree -> tree.tickPassiveEffects(player));
    }

    /**
     * Periodic passive tick logic for werewolves (e.g. passive Regeneration, Night Prowler, Pack Spirit).
     */
    public static void tickWerewolfPassiveEffects(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }

        if (player.tickCount % BEASTLESS_HEAL_INTERVAL_TICKS == 0
                && player.isAlive()
                && !player.isDeadOrDying()) {
            var quests = player.getData(ModAttachments.QUESTS);
            if (isBeastlessActive(trans, quests) && player.getHealth() < player.getMaxHealth()) {
                player.heal(BEASTLESS_HEAL_AMOUNT);
            }
        }

        if (player.tickCount % PASSIVE_REGEN_INTERVAL_TICKS != 0) {
            return;
        }

        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        float regenAmount = calculatePassiveRegenAmount(trans, prog);
        if (regenAmount > 0.0F
                && player.isAlive()
                && !player.isDeadOrDying()
                && player.getHealth() < player.getMaxHealth()) {
            player.heal(regenAmount);
        }

        // Poison immunity (POISON_REDUCTION_2)
        if (prog.hasAbility(WerewolfSkills.POISON_REDUCTION_2) && player.hasEffect(MobEffects.POISON)) {
            player.removeEffect(MobEffects.POISON);
        }

        boolean isBeastForm = trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)
                || trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE);

        // Night Prowler: Night Vision at night or in beast form
        if (prog.hasAbility(WerewolfSkills.NIGHT_PROWLER)) {
            boolean isNight = player.level().isDarkOutside();
            if (isNight || isBeastForm) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.NIGHT_VISION,
                        300,
                        0,
                        true,
                        false,
                        true
                ));
            }
        }

        // Unpleasant Presence: gently repel passive animals within 8 blocks when transformed
        if (isBeastForm && prog.hasAbility(WerewolfSkills.UNPLEASANT_PRESENCE)) {
            AABB box = player.getBoundingBox().inflate(8.0);
            List<Animal> animals = player.level().getEntitiesOfClass(Animal.class, box, animal -> {
                if (animal instanceof Wolf) {
                    return false;
                }
                if (animal instanceof TamableAnimal tamable && tamable.isTame()) {
                    return false;
                }
                return animal.isAlive();
            });
            for (Animal animal : animals) {
                Vec3 away = animal.position().subtract(player.position());
                double distSq = away.lengthSqr();
                if (distSq > 0.001) {
                    Vec3 push = away.normalize().scale(0.35);
                    animal.push(push.x, 0.05, push.z);
                }
            }
        }

        // Bestial Instincts: repel skeletons within 10 blocks when transformed
        if (isBeastForm && prog.hasAbility(WerewolfSkills.BESTIAL_INSTINCTS)) {
            AABB skelBox = player.getBoundingBox().inflate(10.0);
            List<AbstractSkeleton> skeletons = player.level().getEntitiesOfClass(
                    AbstractSkeleton.class, skelBox, LivingEntity::isAlive);
            for (AbstractSkeleton skeleton : skeletons) {
                Vec3 away = skeleton.position().subtract(player.position());
                double distSq = away.lengthSqr();
                if (distSq > 0.001) {
                    Vec3 push = away.normalize().scale(0.4);
                    skeleton.push(push.x, 0.05, push.z);
                }
            }
        }

        // Pack Spirit: +4% ATTACK_DAMAGE & +4% MOVEMENT_SPEED per nearby werewolf or owned wolf (max 4)
        if (prog.hasAbility(WerewolfSkills.PACK_SPIRIT)) {
            AABB packBox = player.getBoundingBox().inflate(24.0);
            int nearbyWerewolves = player.level().getEntitiesOfClass(ServerPlayer.class, packBox, other -> {
                if (other == player || !other.isAlive()) {
                    return false;
                }
                PlayerTransformation otherTrans = other.getData(ModAttachments.TRANSFORMATION);
                return otherTrans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
            }).size();
            int nearbyOwnedWolves = player.level().getEntitiesOfClass(Wolf.class, packBox,
                    wolf -> wolf.isAlive() && wolf.isTame() && wolf.isOwnedBy(player)).size();
            int stacks = WerewolfAbilityRules.calculatePackSpiritStacks(nearbyWerewolves + nearbyOwnedWolves);
            applyPackSpiritModifiers(player, stacks);
        } else {
            removePackSpiritModifiers(player);
        }

        // Reconcile Carnage if passive/form/archetype condition no longer holds
        if (CARNAGE_STACKS.containsKey(player.getUUID())) {
            var quests = player.getData(ModAttachments.QUESTS);
            if (!isCarnageActive(trans, quests)) {
                resetCarnageStacks(player);
            }
        }

        // Born Leader: +3.0 ATTACK_DAMAGE & +6.0 ARMOR to owned wolves within 20 blocks (TTL aura)
        AABB leaderCleanupBox = player.getBoundingBox().inflate(32.0);
        List<Wolf> nearbyWolves = player.level().getEntitiesOfClass(Wolf.class, leaderCleanupBox,
                wolf -> wolf.isAlive() && wolf.isTame() && wolf.isOwnedBy(player));
        boolean hasBornLeader = prog.hasAbility(WerewolfSkills.BORN_LEADER);
        long gameTime = player.level().getGameTime();
        for (Wolf wolf : nearbyWolves) {
            boolean inRange = player.isAlive() && hasBornLeader && wolf.distanceToSqr(player) <= BORN_LEADER_RANGE_SQ;
            if (inRange) {
                wolf.getPersistentData().putLong(KEY_BORN_LEADER_UNTIL, gameTime + BORN_LEADER_AURA_TTL_TICKS);
                applyBornLeaderModifiers(wolf, true);
            } else {
                wolf.getPersistentData().remove(KEY_BORN_LEADER_UNTIL);
                applyBornLeaderModifiers(wolf, false);
            }
            reconcileAlphaStrikeBuff(wolf, gameTime);
        }
    }

    /**
     * Pure validation logic for active ability triggering (for server handling and JUnit tests).
     */
    public static ActivationResult validateActivation(PlayerTransformation trans, PlayerProgression prog, Identifier abilityId) {
        Optional<Identifier> archetypeOpt = trans.getArchetypeId();
        if (archetypeOpt.isEmpty()) {
            return ActivationResult.NO_ARCHETYPE;
        }
        Optional<ArchetypeSkillTree> treeOpt = SkillRegistry.getTree(archetypeOpt.get());
        if (treeOpt.isEmpty()) {
            return ActivationResult.NO_ARCHETYPE;
        }
        if (!treeOpt.get().hasActiveHandler(abilityId)) {
            return ActivationResult.UNKNOWN_ABILITY;
        }
        if (!prog.hasAbility(abilityId)) {
            return ActivationResult.NOT_UNLOCKED;
        }
        if (!prog.isCooldownReady(abilityId)) {
            return ActivationResult.ON_COOLDOWN;
        }
        return ActivationResult.SUCCESS;
    }

    public static void cycleSelectedActiveAbility(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        Optional<ArchetypeSkillTree> treeOpt = trans.getArchetypeId().flatMap(SkillRegistry::getTree);
        if (treeOpt.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.nocturna.no_archetype"), true);
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        Optional<Identifier> nextOpt = AbilitySelectionRules.cycleSelectedActiveAbility(
                prog.getSelectedActiveAbility(),
                prog.getUnlockedAbilities(),
                treeOpt.get().getCyclableActiveAbilities()
        );
        if (nextOpt.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.nocturna.no_active_ability"), true);
            return;
        }
        Identifier nextId = nextOpt.get();
        PlayerProgression updated = prog.withSelectedActiveAbility(Optional.of(nextId));
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        Component abilityName = Component.translatable("ability." + nextId.getNamespace() + "." + nextId.getPath().replace('/', '.'));
        int cooldownTicks = updated.getCooldown(nextId);
        if (cooldownTicks > 0) {
            int seconds = (cooldownTicks + 19) / 20;
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.ability_selected_cooldown", abilityName, seconds),
                    true
            );
        } else {
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.ability_selected_ready", abilityName),
                    true
            );
        }
    }

    public static ActivationResult activateSelectedAbility(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return ActivationResult.NO_ARCHETYPE;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        Optional<ArchetypeSkillTree> treeOpt = trans.getArchetypeId().flatMap(SkillRegistry::getTree);
        if (treeOpt.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.nocturna.no_archetype"), true);
            return ActivationResult.NO_ARCHETYPE;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        Optional<Identifier> targetOpt = AbilitySelectionRules.resolveActiveAbilityToActivate(
                prog.getSelectedActiveAbility(),
                prog.getUnlockedAbilities(),
                treeOpt.get().getCyclableActiveAbilities()
        );
        if (targetOpt.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.nocturna.no_active_ability"), true);
            return ActivationResult.NOT_UNLOCKED;
        }
        Identifier targetId = targetOpt.get();
        if (!prog.getSelectedActiveAbility().equals(Optional.of(targetId))) {
            prog = prog.withSelectedActiveAbility(Optional.of(targetId));
            player.setData(ModAttachments.PROGRESSION, prog);
            player.syncData(ModAttachments.PROGRESSION);
        }
        return activateAbility(player, targetId);
    }

    /**
     * Server-side authoritative activation of an active ability.
     */
    public static ActivationResult activateAbility(ServerPlayer player, Identifier abilityId) {
        if (player.level().isClientSide()) {
            return ActivationResult.NO_ARCHETYPE;
        }

        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        ActivationResult result = validateActivation(trans, prog, abilityId);

        if (result == ActivationResult.ON_COOLDOWN) {
            int remainingSeconds = (prog.getCooldown(abilityId) + 19) / 20;
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.ability_on_cooldown", remainingSeconds),
                    true
            );
            return result;
        } else if (result == ActivationResult.NOT_UNLOCKED) {
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.ability_not_unlocked"),
                    true
            );
            return result;
        } else if (result == ActivationResult.NO_ARCHETYPE) {
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.no_archetype"),
                    true
            );
            return result;
        } else if (result != ActivationResult.SUCCESS) {
            return result;
        }

        ArchetypeSkillTree tree = trans.getArchetypeId().flatMap(SkillRegistry::getTree).orElseThrow();
        tree.activateAbility(player, abilityId);

        return ActivationResult.SUCCESS;
    }

    public static void applyBestialRage(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        // Apply +8% ADD_MULTIPLIED_TOTAL attribute modifiers
        applyBestialRageModifiers(player);

        // Legacy costs: Blindness (90 ticks) and Hunger (300 ticks)
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 90, 0, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 2, false, true, true));

        // Per-player cooldown 45s (900 ticks), Active buff timer 15s (300 ticks)
        PlayerProgression updated = prog
                .setCooldown(WerewolfSkills.BESTIAL_RAGE, BESTIAL_RAGE_COOLDOWN_TICKS)
                .setCooldown(WerewolfSkills.BESTIAL_RAGE_TIMER, BESTIAL_RAGE_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);

        // Immediate sync on cooldown start
        player.syncData(ModAttachments.PROGRESSION);

        player.sendSystemMessage(
                Component.translatable("message.nocturna.bestial_rage_activated"),
                true
        );
    }

    public static void applyBestialRageModifiers(LivingEntity entity) {
        removeBestialRageModifiers(entity);

        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.addTransientModifier(new AttributeModifier(
                    MODIFIER_BESTIAL_RAGE_ATTACK_DAMAGE,
                    0.08,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }

        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.addTransientModifier(new AttributeModifier(
                    MODIFIER_BESTIAL_RAGE_MOVEMENT_SPEED,
                    0.08,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }

        AttributeInstance attackSpeed = entity.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeed != null) {
            attackSpeed.addTransientModifier(new AttributeModifier(
                    MODIFIER_BESTIAL_RAGE_ATTACK_SPEED,
                    0.08,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    public static void removeBestialRageModifiers(LivingEntity entity) {
        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(MODIFIER_BESTIAL_RAGE_ATTACK_DAMAGE);
        }

        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_BESTIAL_RAGE_MOVEMENT_SPEED);
        }

        AttributeInstance attackSpeed = entity.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeed != null) {
            attackSpeed.removeModifier(MODIFIER_BESTIAL_RAGE_ATTACK_SPEED);
        }
    }

    public static void applyHyperArmor(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        removeHyperArmorModifiers(player);

        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.addTransientModifier(new AttributeModifier(
                    MODIFIER_HYPER_ARMOR_KNOCKBACK,
                    1.0,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        PlayerProgression updated = prog
                .setCooldown(WerewolfSkills.HYPER_ARMOR, HYPER_ARMOR_COOLDOWN_TICKS)
                .setCooldown(WerewolfSkills.HYPER_ARMOR_TIMER, HYPER_ARMOR_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        player.sendSystemMessage(Component.translatable("message.nocturna.hyper_armor_activated"), true);
    }

    public static void removeHyperArmorModifiers(LivingEntity entity) {
        AttributeInstance kb = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(MODIFIER_HYPER_ARMOR_KNOCKBACK);
        }
    }

    public static void triggerSurvivalInstinct(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        removeSurvivalInstinctModifiers(player);

        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.addTransientModifier(new AttributeModifier(
                    MODIFIER_SURVIVAL_INSTINCT_SPEED,
                    0.15,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }

        PlayerProgression updated = prog
                .setCooldown(WerewolfSkills.SURVIVAL_INSTINCT, SURVIVAL_INSTINCT_COOLDOWN_TICKS)
                .setCooldown(WerewolfSkills.SURVIVAL_INSTINCT_TIMER, SURVIVAL_INSTINCT_DURATION_TICKS)
                .setCooldown(WerewolfSkills.SURVIVAL_INSTINCT_SPEED_TIMER, SURVIVAL_INSTINCT_SPEED_DURATION_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        player.sendSystemMessage(Component.translatable("message.nocturna.survival_instinct_triggered"), true);
    }

    public static void removeSurvivalInstinctModifiers(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_SURVIVAL_INSTINCT_SPEED);
        }
    }

    public static void applyPackSpiritModifiers(LivingEntity entity, int stacks) {
        removePackSpiritModifiers(entity);
        if (stacks <= 0) {
            return;
        }
        double bonus = 0.04 * stacks;
        applyTempMultipliedModifier(entity.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_PACK_SPIRIT_ATTACK, bonus);
        applyTempMultipliedModifier(entity.getAttribute(Attributes.MOVEMENT_SPEED), MODIFIER_PACK_SPIRIT_SPEED, bonus);
    }

    public static void removePackSpiritModifiers(LivingEntity entity) {
        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(MODIFIER_PACK_SPIRIT_ATTACK);
        }
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(MODIFIER_PACK_SPIRIT_SPEED);
        }
    }

    public static void applyAlphaStrike(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        AABB searchBox = player.getBoundingBox().inflate(64.0);
        List<Wolf> ownedWolves = player.level().getEntitiesOfClass(Wolf.class, searchBox,
                wolf -> wolf.isAlive() && wolf.isTame() && wolf.isOwnedBy(player));
        ownedWolves.sort(Comparator.comparingDouble(w -> w.distanceToSqr(player)));

        int maxWolves = Math.min(6, ownedWolves.size());
        LivingEntity target = player.getLastHurtMob();
        if (target == null || !target.isAlive() || target == player) {
            target = player.getLastHurtByMob();
        }
        if (target != null && (!target.isAlive() || target == player)) {
            target = null;
        }

        long expiresAt = player.level().getGameTime() + ALPHA_STRIKE_DURATION_TICKS;
        for (int i = 0; i < maxWolves; i++) {
            Wolf wolf = ownedWolves.get(i);
            double angle = (2.0 * Math.PI * i) / Math.max(1, maxWolves);
            double radius = 2.5;
            double tx = player.getX() + Math.cos(angle) * radius;
            double tz = player.getZ() + Math.sin(angle) * radius;
            wolf.teleportTo(tx, player.getY(), tz);

            if (wolf.isInSittingPose()) {
                wolf.setInSittingPose(false);
            }
            if (target != null) {
                wolf.setTarget(target);
            }

            applyAlphaStrikeModifiers(wolf, true);
            wolf.getPersistentData().putLong(KEY_ALPHA_STRIKE_UNTIL, expiresAt);
        }

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WOLF_STEP.value(), SoundSource.PLAYERS, 1.0F, 0.75F);

        PlayerProgression updated = prog.setCooldown(WerewolfSkills.ALPHA_STRIKE, ALPHA_STRIKE_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        player.sendSystemMessage(Component.translatable("message.nocturna.alpha_strike_activated"), true);
    }

    public static boolean isPackBuffExpired(long currentGameTime, long expiresAtGameTime) {
        return expiresAtGameTime <= 0L || currentGameTime >= expiresAtGameTime;
    }

    public static boolean isBornLeaderAuraValid(
            long currentGameTime,
            long expiresAtGameTime,
            boolean ownerPresentAndAlive,
            boolean ownerSameDimension,
            boolean ownerHasAbility,
            double distanceSq
    ) {
        return !isPackBuffExpired(currentGameTime, expiresAtGameTime)
                && ownerPresentAndAlive
                && ownerSameDimension
                && ownerHasAbility
                && distanceSq <= BORN_LEADER_RANGE_SQ;
    }

    public static void applyBornLeaderModifiers(Wolf wolf, boolean active) {
        applyOrRemoveModifier(wolf.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_BORN_LEADER_ATTACK, active ? 3.0 : 0.0);
        applyOrRemoveModifier(wolf.getAttribute(Attributes.ARMOR), MODIFIER_BORN_LEADER_ARMOR, active ? 6.0 : 0.0);
    }

    public static void applyAlphaStrikeModifiers(Wolf wolf, boolean active) {
        applyTempMultipliedModifier(wolf.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_ALPHA_STRIKE_ATTACK, active ? 0.30 : 0.0);
        applyTempMultipliedModifier(wolf.getAttribute(Attributes.MOVEMENT_SPEED), MODIFIER_ALPHA_STRIKE_SPEED, active ? 0.25 : 0.0);
    }

    /**
     * Reconciles Born Leader and Alpha Strike transient modifiers and persistent expiry markers
     * directly on the {@link Wolf} entity (on chunk load/join and periodic wolf ticks),
     * independent of owner proximity or world-wide entity scans.
     */
    public static void reconcileWolfPackBuffs(Wolf wolf) {
        if (!(wolf.level() instanceof ServerLevel level)) {
            return;
        }
        long gameTime = level.getGameTime();
        reconcileBornLeaderBuff(wolf, level, gameTime);
        reconcileAlphaStrikeBuff(wolf, gameTime);
    }

    private static void reconcileBornLeaderBuff(Wolf wolf, ServerLevel level, long gameTime) {
        var data = wolf.getPersistentData();
        boolean hasMarker = data.contains(KEY_BORN_LEADER_UNTIL);
        if (!hasMarker) {
            AttributeInstance attack = wolf.getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeInstance armor = wolf.getAttribute(Attributes.ARMOR);
            if ((attack != null && attack.hasModifier(MODIFIER_BORN_LEADER_ATTACK))
                    || (armor != null && armor.hasModifier(MODIFIER_BORN_LEADER_ARMOR))) {
                applyBornLeaderModifiers(wolf, false);
            }
            return;
        }

        long bornUntil = data.getLongOr(KEY_BORN_LEADER_UNTIL, 0L);
        LivingEntity owner = wolf.isTame() ? wolf.getOwner() : null;
        boolean ownerPresentAndAlive = owner instanceof ServerPlayer sp && sp.isAlive() && !sp.isDeadOrDying();
        boolean ownerSameDimension = ownerPresentAndAlive && owner.level() == level;
        boolean ownerHasAbility = owner instanceof ServerPlayer sp
                && sp.getData(ModAttachments.TRANSFORMATION).isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                && sp.getData(ModAttachments.PROGRESSION).hasAbility(WerewolfSkills.BORN_LEADER);
        double distSq = ownerSameDimension ? wolf.distanceToSqr(owner) : Double.MAX_VALUE;

        if (isBornLeaderAuraValid(gameTime, bornUntil, ownerPresentAndAlive, ownerSameDimension, ownerHasAbility, distSq)) {
            applyBornLeaderModifiers(wolf, true);
        } else {
            data.remove(KEY_BORN_LEADER_UNTIL);
            applyBornLeaderModifiers(wolf, false);
        }
    }

    private static void reconcileAlphaStrikeBuff(Wolf wolf, long gameTime) {
        var data = wolf.getPersistentData();
        boolean hasMarker = data.contains(KEY_ALPHA_STRIKE_UNTIL);
        if (!hasMarker) {
            AttributeInstance attack = wolf.getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeInstance speed = wolf.getAttribute(Attributes.MOVEMENT_SPEED);
            if ((attack != null && attack.hasModifier(MODIFIER_ALPHA_STRIKE_ATTACK))
                    || (speed != null && speed.hasModifier(MODIFIER_ALPHA_STRIKE_SPEED))) {
                applyAlphaStrikeModifiers(wolf, false);
            }
            return;
        }

        long alphaUntil = data.getLongOr(KEY_ALPHA_STRIKE_UNTIL, 0L);
        if (isPackBuffExpired(gameTime, alphaUntil)) {
            data.remove(KEY_ALPHA_STRIKE_UNTIL);
            applyAlphaStrikeModifiers(wolf, false);
        } else {
            applyAlphaStrikeModifiers(wolf, true);
        }
    }

    public static void applyBury(ServerPlayer player) {
        ServerLevel level = player.level();
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookEnd = eyePos.add(player.getLookAngle().scale(4.0));
        BlockHitResult hit = level.clip(new ClipContext(
                eyePos, lookEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));

        if (hit.getType() != HitResult.Type.BLOCK) {
            net.minecraft.nbt.CompoundTag data = player.getPersistentData();
            if (!data.getBooleanOr("nocturna_bury_has_stash", false)) {
                player.sendSystemMessage(Component.translatable("message.nocturna.bury_none"), true);
                return;
            }
            boolean nowTracking = !data.getBooleanOr("nocturna_bury_tracking", false);
            data.putBoolean("nocturna_bury_tracking", nowTracking);
            if (!nowTracking) {
                player.sendSystemMessage(Component.translatable("message.nocturna.bury_tracking_off"), true);
            }
            return;
        }

        BlockPos targetPos = hit.getBlockPos();

        BlockState existingState = level.getBlockState(targetPos);
        if (!WerewolfUtilityRules.isBuryableBlock(existingState.getBlock())
                || level.getBlockEntity(targetPos) != null) {
            player.sendSystemMessage(Component.translatable("message.nocturna.bury_invalid_block"), true);
            return;
        }

        level.setBlockAndUpdate(targetPos, ModBlocks.BURIED_STASH.get().defaultBlockState());
        if (level.getBlockEntity(targetPos) instanceof cz.wolfyr.nocturna.core.block.BuriedStashBlockEntity stash) {
            stash.setOwnerUuid(player.getUUID());
        }
        net.minecraft.nbt.CompoundTag data = player.getPersistentData();
        data.putBoolean("nocturna_bury_has_stash", true);
        data.putInt("nocturna_bury_x", targetPos.getX());
        data.putInt("nocturna_bury_y", targetPos.getY());
        data.putInt("nocturna_bury_z", targetPos.getZ());
        data.putString("nocturna_bury_dim", level.dimension().identifier().toString());
        level.playSound(null, targetPos, net.minecraft.sounds.SoundEvents.GRAVEL_BREAK,
                SoundSource.BLOCKS, 1.0F, 0.9F);
        level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, existingState),
                targetPos.getX() + 0.5, targetPos.getY() + 1.05, targetPos.getZ() + 0.5,
                16, 0.3, 0.1, 0.3, 0.05
        );

        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        PlayerProgression updated = prog.setCooldown(WerewolfSkills.BURY, BURY_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        player.sendSystemMessage(
                Component.translatable("message.nocturna.bury_created",
                        targetPos.getX(), targetPos.getY(), targetPos.getZ()),
                true
        );
    }

    public static void applyTracking(ServerPlayer player) {
        ServerLevel level = player.level();
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        int range = WerewolfUtilityRules.calculateTrackingRange(prog.getLevel());

        List<LivingEntity> tracked = new java.util.ArrayList<>();
        LivingEntity lastTarget = player.getLastHurtMob();
        if (lastTarget == null || !lastTarget.isAlive() || lastTarget == player
                || lastTarget.distanceToSqr(player) > (double) range * range) {
            lastTarget = player.getLastHurtByMob();
        }
        LivingEntity primaryTarget = null;
        if (lastTarget != null && lastTarget.isAlive() && lastTarget != player
                && lastTarget.distanceToSqr(player) <= (double) range * range) {
            primaryTarget = lastTarget;
            tracked.add(primaryTarget);
        }

        AABB box = player.getBoundingBox().inflate(range);
        List<ServerPlayer> otherPlayers = level.getEntitiesOfClass(ServerPlayer.class, box,
                other -> other != player && other.isAlive() && !other.isSpectator());
        otherPlayers.sort(Comparator.comparingDouble(p -> p.distanceToSqr(player)));
        for (ServerPlayer other : otherPlayers) {
            if (tracked.size() >= 5) break;
            if (!tracked.contains(other)) {
                tracked.add(other);
            }
        }
        if (tracked.size() < 5) {
            List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, box,
                    entity -> entity != player && entity.isAlive());
            mobs.sort(Comparator.comparingDouble(m -> m.distanceToSqr(player)));
            for (LivingEntity mob : mobs) {
                if (tracked.size() >= 5) break;
                if (!tracked.contains(mob)) {
                    tracked.add(mob);
                }
            }
        }

        PlayerProgression updated = prog.setCooldown(WerewolfSkills.TRACKING, TRACKING_COOLDOWN_TICKS);
        player.setData(ModAttachments.PROGRESSION, updated);
        player.syncData(ModAttachments.PROGRESSION);

        if (tracked.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.nocturna.tracking_none"), true);
            return;
        }

        for (LivingEntity target : tracked) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false, true));
        }

        LivingEntity compassTarget = primaryTarget != null ? primaryTarget : tracked.get(0);
        if (primaryTarget != null) {
            // Distinct visual highlight for the primary tracked target
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    primaryTarget.getX(), primaryTarget.getY() + primaryTarget.getBbHeight() + 0.5, primaryTarget.getZ(),
                    12, 0.25, 0.25, 0.25, 0.02);
        }

        net.minecraft.nbt.CompoundTag data = player.getPersistentData();
        data.putString("nocturna_tracking_target_uuid", compassTarget.getUUID().toString());
        data.putLong("nocturna_tracking_until", level.getGameTime() + 200L);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.WOLF_STEP.value(), SoundSource.PLAYERS, 1.0F, 1.2F);

        Vec3 start = player.getEyePosition();
        Vec3 dir = compassTarget.getEyePosition().subtract(start).normalize();
        for (int i = 1; i <= 6; i++) {
            Vec3 p = start.add(dir.scale(i * 0.6));
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }

        int distance = (int) Math.round(Math.sqrt(compassTarget.distanceToSqr(player)));
        String dirKey = WerewolfUtilityRules.getCardinalDirectionKey(
                compassTarget.getX() - player.getX(),
                compassTarget.getZ() - player.getZ()
        );
        player.sendSystemMessage(
                Component.translatable("message.nocturna.tracking_found",
                        distance, Component.translatable(dirKey)),
                true
        );
    }

    private static void applyTempMultipliedModifier(AttributeInstance attr, Identifier modifierId, double amount) {
        if (attr == null) {
            return;
        }
        attr.removeModifier(modifierId);
        if (amount > 0.0) {
            attr.addTransientModifier(new AttributeModifier(
                    modifierId,
                    amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private SkillService() {}
}
