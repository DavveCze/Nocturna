package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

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

    public static final Identifier MODIFIER_BESTIAL_RAGE_ATTACK_DAMAGE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_rage_attack_damage");

    public static final Identifier MODIFIER_BESTIAL_RAGE_MOVEMENT_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_rage_movement_speed");

    public static final Identifier MODIFIER_BESTIAL_RAGE_ATTACK_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bestial_rage_attack_speed");

    public static final int BESTIAL_RAGE_DURATION_TICKS = 300; // 15 seconds
    public static final int BESTIAL_RAGE_COOLDOWN_TICKS = 900; // 45 seconds

    public enum ActivationResult {
        SUCCESS,
        NOT_WEREWOLF,
        NOT_UNLOCKED,
        ON_COOLDOWN,
        UNKNOWN_ABILITY
    }

    public enum UnlockResult {
        SUCCESS,
        NOT_WEREWOLF,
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
        Optional<AbilityDefinition> defOpt = WerewolfSkills.get(abilityId);
        if (defOpt.isEmpty()) {
            return false;
        }

        AbilityDefinition def = defOpt.get();

        // 1. If ability belongs to an exclusive group, check if any ability in a conflicting group is unlocked
        if (def.exclusiveGroup().isPresent()) {
            String myGroup = def.exclusiveGroup().get();
            for (Identifier unlockedId : prog.getUnlockedAbilities()) {
                Optional<AbilityDefinition> unlockedDef = WerewolfSkills.get(unlockedId);
                if (unlockedDef.isPresent() && unlockedDef.get().exclusiveGroup().isPresent()) {
                    String unlockedGroup = unlockedDef.get().exclusiveGroup().get();
                    if (WerewolfSkills.areGroupsConflicting(myGroup, unlockedGroup)) {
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
                    if (isAbilityExcluded(prog, parentId)) {
                        return true;
                    }
                }
            } else {
                // ANY
                boolean allParentsExcluded = true;
                for (Identifier parentId : def.parents()) {
                    if (!isAbilityExcluded(prog, parentId)) {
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
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return UnlockResult.NOT_WEREWOLF;
        }

        Optional<AbilityDefinition> defOpt = WerewolfSkills.get(abilityId);
        if (defOpt.isEmpty()) {
            return UnlockResult.UNKNOWN_ABILITY;
        }

        AbilityDefinition def = defOpt.get();

        if (prog.hasAbility(abilityId)) {
            return UnlockResult.ALREADY_UNLOCKED;
        }

        if (isAbilityExcluded(prog, abilityId)) {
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
            return UnlockResult.NOT_WEREWOLF;
        }

        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        UnlockResult result = validateUnlock(trans, prog, abilityId);
        if (result != UnlockResult.SUCCESS) {
            return result;
        }

        AbilityDefinition def = WerewolfSkills.get(abilityId).orElseThrow();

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

    /**
     * Applies/refreshes form-scaled passive attribute modifiers (strength, armor, armor toughness).
     * Ensures only the highest tier is active and cleans up previous/other-form modifiers.
     */
    public static void applyPassiveModifiers(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        PassiveBonuses bonuses = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                ? calculatePassiveBonuses(trans.getActiveFormId(), prog)
                : PassiveBonuses.ZERO;

        applyOrRemoveModifier(player.getAttribute(Attributes.ATTACK_DAMAGE), MODIFIER_STRENGTH, bonuses.attackDamage());
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR), MODIFIER_ARMOR, bonuses.armor());
        applyOrRemoveModifier(player.getAttribute(Attributes.ARMOR_TOUGHNESS), MODIFIER_ARMOR_TOUGHNESS, bonuses.armorToughness());
        applyFormLevelScale(player, trans, prog);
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
     * Periodic passive tick logic (e.g. passive Regeneration).
     */
    public static void tickPassiveEffects(ServerPlayer player) {
        if (player.tickCount % 40 != 0) {
            return;
        }

        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }

        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        int regenAmp = -1;
        if (prog.hasAbility(WerewolfSkills.FASTER_REGENERATION)) {
            regenAmp = 1; // Regeneration II
        } else if (prog.hasAbility(WerewolfSkills.REGENERATION)) {
            regenAmp = 0; // Regeneration I
        }

        // Dire Form always has passive regeneration +1 tier above normal form regeneration
        boolean isDire = trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE);
        if (isDire) {
            regenAmp = (regenAmp >= 0) ? regenAmp + 1 : 1; // Minimum Regeneration II in Dire Form
        }

        if (regenAmp >= 0) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.REGENERATION,
                    80, // duration 4 seconds
                    regenAmp,
                    true,  // ambient
                    false, // visible particles
                    true   // icon
            ));

            // Direct heal every 40 ticks (2 seconds) so supernatural werewolf regeneration
            // ALWAYS restores health, even when the hunger bar is depleted or when under Hunger effect
            if (player.getHealth() < player.getMaxHealth()) {
                float healAmount = (regenAmp >= 2) ? 2.0F : (regenAmp >= 1 ? 1.5F : 1.0F);
                player.heal(healAmount);
            }
        }
    }

    /**
     * Pure validation logic for active ability triggering (for server handling and JUnit tests).
     */
    public static ActivationResult validateActivation(PlayerTransformation trans, PlayerProgression prog, Identifier abilityId) {
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return ActivationResult.NOT_WEREWOLF;
        }
        if (!prog.hasAbility(abilityId)) {
            return ActivationResult.NOT_UNLOCKED;
        }
        if (!prog.isCooldownReady(abilityId)) {
            return ActivationResult.ON_COOLDOWN;
        }
        if (WerewolfSkills.BESTIAL_RAGE.equals(abilityId)) {
            return ActivationResult.SUCCESS;
        }
        return ActivationResult.UNKNOWN_ABILITY;
    }

    /**
     * Server-side authoritative activation of an active ability.
     */
    public static ActivationResult activateAbility(ServerPlayer player, Identifier abilityId) {
        if (player.level().isClientSide()) {
            return ActivationResult.NOT_WEREWOLF;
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
        } else if (result == ActivationResult.NOT_WEREWOLF) {
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.not_werewolf"),
                    true
            );
            return result;
        } else if (result != ActivationResult.SUCCESS) {
            return result;
        }

        if (WerewolfSkills.BESTIAL_RAGE.equals(abilityId)) {
            applyBestialRage(player);
        }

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

    private SkillService() {}
}
