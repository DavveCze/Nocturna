package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

    public static final Identifier MODIFIER_ARMOR_TOUGHNESS =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_armor_toughness");

    public enum UnlockResult {
        SUCCESS,
        NOT_WEREWOLF,
        UNKNOWN_ABILITY,
        ALREADY_UNLOCKED,
        MISSING_PARENT,
        NOT_ENOUGH_POINTS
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

        for (Identifier parentId : def.parents()) {
            if (!prog.hasAbility(parentId)) {
                return UnlockResult.MISSING_PARENT;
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
     * Applies/refreshes passive attribute modifiers (strength, armor toughness).
     * Ensures only the highest tier is active and cleans up previous tiers.
     */
    public static void applyPassiveModifiers(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);

        boolean isWerewolf = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);

        // 1. Attack Damage (Strength I: +2, Strength II: +3, Strength III: +4)
        AttributeInstance attackAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            attackAttr.removeModifier(MODIFIER_STRENGTH);
            if (isWerewolf) {
                double bonus = 0.0;
                if (prog.hasAbility(WerewolfSkills.STRENGTH_3)) {
                    bonus = 4.0;
                } else if (prog.hasAbility(WerewolfSkills.STRENGTH_2)) {
                    bonus = 3.0;
                } else if (prog.hasAbility(WerewolfSkills.STRENGTH_1)) {
                    bonus = 2.0;
                }

                if (bonus > 0.0) {
                    attackAttr.addTransientModifier(new AttributeModifier(
                            MODIFIER_STRENGTH,
                            bonus,
                            AttributeModifier.Operation.ADD_VALUE
                    ));
                }
            }
        }

        // 2. Armor Toughness (Armor I: +2, Armor II: +4, Armor III: +8)
        AttributeInstance toughnessAttr = player.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughnessAttr != null) {
            toughnessAttr.removeModifier(MODIFIER_ARMOR_TOUGHNESS);
            if (isWerewolf) {
                double bonus = 0.0;
                if (prog.hasAbility(WerewolfSkills.ARMOR_3)) {
                    bonus = 8.0;
                } else if (prog.hasAbility(WerewolfSkills.ARMOR_2)) {
                    bonus = 4.0;
                } else if (prog.hasAbility(WerewolfSkills.ARMOR_1)) {
                    bonus = 2.0;
                }

                if (bonus > 0.0) {
                    toughnessAttr.addTransientModifier(new AttributeModifier(
                            MODIFIER_ARMOR_TOUGHNESS,
                            bonus,
                            AttributeModifier.Operation.ADD_VALUE
                    ));
                }
            }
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

        if (regenAmp >= 0) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.REGENERATION,
                    80, // duration 4 seconds
                    regenAmp,
                    true,  // ambient
                    false, // visible particles
                    true   // icon
            ));
        }
    }

    private SkillService() {}
}
