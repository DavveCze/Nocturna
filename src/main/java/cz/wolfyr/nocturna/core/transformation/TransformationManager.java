package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Server-authoritative manager for player transformations and attribute modifiers.
 */
public final class TransformationManager {

    /**
     * Sets the archetype for a player (e.g. werewolf). Server-only.
     */
    public static void setArchetype(ServerPlayer player, Identifier archetypeId) {
        if (player.level().isClientSide()) {
            return;
        }
        PlayerTransformation current = player.getData(ModAttachments.TRANSFORMATION);
        PlayerTransformation updated = current.withArchetype(archetypeId);
        player.setData(ModAttachments.TRANSFORMATION, updated);

        // Ensure player progression is unlocked for basic werewolf core skills
        if (NocturnaConstants.ARCHETYPE_WEREWOLF.equals(archetypeId)) {
            PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
            PlayerProgression updatedProg = prog;
            for (Identifier innate : cz.wolfyr.nocturna.core.skill.WerewolfSkills.getInnateCoreSkills()) {
                if (!updatedProg.hasAbility(innate)) {
                    updatedProg = updatedProg.unlockAbility(innate);
                }
            }
            if (updatedProg != prog) {
                player.setData(ModAttachments.PROGRESSION, updatedProg);
            }
            cz.wolfyr.nocturna.core.skill.SkillService.applyPassiveModifiers(player);
        }
    }

    /**
     * Clears player archetype and reverts to human form. Server-only.
     */
    public static void clearArchetype(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return;
        }
        revertToHuman(player);
        player.setData(ModAttachments.TRANSFORMATION, PlayerTransformation.DEFAULT);
        player.setData(ModAttachments.PROGRESSION, PlayerProgression.DEFAULT);
        cz.wolfyr.nocturna.core.skill.SkillService.applyPassiveModifiers(player);
    }

    /**
     * Toggles between human form and wolf form for werewolves. Server-only.
     */
    public static boolean toggleWolfForm(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return false;
        }

        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
            return revertToHuman(player);
        } else {
            return transformToWolf(player);
        }
    }

    /**
     * Transforms the player into Wolf Form and applies attribute modifiers.
     */
    public static boolean transformToWolf(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return false;
        }
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
            return true;
        }

        // Apply attribute modifiers
        applyWolfFormModifiers(player);
        player.heal((float) NocturnaConstants.WOLF_FORM_HEALTH_BONUS);

        // Update transformation attachment
        player.setData(ModAttachments.TRANSFORMATION, trans.withForm(NocturnaConstants.FORM_WEREWOLF_WOLF));
        player.refreshDimensions();
        return true;
    }

    /**
     * Reverts player to Human Form and removes form attribute modifiers.
     */
    public static boolean revertToHuman(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (trans.isHuman()) {
            removeWolfFormModifiers(player);
            player.refreshDimensions();
            return true;
        }

        removeWolfFormModifiers(player);
        player.setData(ModAttachments.TRANSFORMATION, trans.withForm(NocturnaConstants.FORM_HUMAN));
        player.refreshDimensions();
        return true;
    }

    /**
     * Removes form attribute modifiers cleanly.
     */
    public static void removeWolfFormModifiers(ServerPlayer player) {
        AttributeInstance healthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.removeModifier(NocturnaConstants.MODIFIER_WOLF_HEALTH);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(NocturnaConstants.MODIFIER_WOLF_SPEED);
        }
    }

    public static void applyWolfFormModifiers(ServerPlayer player) {
        AttributeInstance healthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.removeModifier(NocturnaConstants.MODIFIER_WOLF_HEALTH);
            healthAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_WOLF_HEALTH,
                    NocturnaConstants.WOLF_FORM_HEALTH_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(NocturnaConstants.MODIFIER_WOLF_SPEED);
            speedAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_WOLF_SPEED,
                    NocturnaConstants.WOLF_FORM_SPEED_BONUS,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE
            ));
        }
    }

    private TransformationManager() {}
}
