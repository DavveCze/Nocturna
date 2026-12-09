package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.network.HowlAnimationPayload;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariant;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for player transformations and attribute modifiers.
 */
public final class TransformationManager {

    /**
     * Sets the archetype for a player (e.g. werewolf, hunter). Server-only.
     * Mutually exclusive with any previously active archetype.
     */
    public static void setArchetype(ServerPlayer player, Identifier archetypeId) {
        if (player.level().isClientSide()) {
            return;
        }
        if (archetypeId == null) {
            clearArchetype(player);
            return;
        }

        PlayerTransformation current = player.getData(ModAttachments.TRANSFORMATION);
        if (current.hasArchetype() && !current.isArchetype(archetypeId)) {
            revertToHuman(player);
            current.getArchetypeId().ifPresent(oldId ->
                    cz.wolfyr.nocturna.core.skill.SkillService.clearArchetypeState(player, oldId));
            player.setData(ModAttachments.TRANSFORMATION, PlayerTransformation.DEFAULT.withArchetype(archetypeId));
            player.setData(ModAttachments.PROGRESSION, PlayerProgression.DEFAULT);
        } else {
            PlayerTransformation updated = current.withArchetype(archetypeId);
            if (!NocturnaConstants.ARCHETYPE_WEREWOLF.equals(archetypeId)) {
                updated = PlayerTransformation.DEFAULT.withArchetype(archetypeId);
            }
            player.setData(ModAttachments.TRANSFORMATION, updated);
        }

        // Ensure player progression is unlocked for innate core skills of the archetype
        cz.wolfyr.nocturna.core.skill.SkillRegistry.getTree(archetypeId).ifPresent(tree -> {
            PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
            PlayerProgression updatedProg = prog;
            for (Identifier innate : tree.getInnateCoreSkills()) {
                if (!updatedProg.hasAbility(innate)) {
                    updatedProg = updatedProg.unlockAbility(innate);
                }
            }
            if (updatedProg != prog) {
                player.setData(ModAttachments.PROGRESSION, updatedProg);
            }
        });

        cz.wolfyr.nocturna.core.skill.SkillService.applyPassiveModifiers(player);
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
        cz.wolfyr.nocturna.core.skill.SkillService.clearAllArchetypeState(player);
    }

    public static boolean isWolfFormArmor(ItemStack stack) {
        return !stack.isEmpty() && stack.is(WOLF_FORM_ARMOR_TAG);
    }

    private static final TagKey<Item> WOLF_FORM_ARMOR_TAG =
            TagKey.create(Registries.ITEM, NocturnaConstants.TAG_WOLF_FORM_ARMOR);

    private static final Set<UUID> PENDANT_VOLUNTARY_GRANTS = ConcurrentHashMap.newKeySet();

    public static void grantPendantVoluntaryTransform(UUID playerId) {
        PENDANT_VOLUNTARY_GRANTS.add(playerId);
    }

    public static boolean hasPendantVoluntaryTransform(UUID playerId) {
        return PENDANT_VOLUNTARY_GRANTS.contains(playerId);
    }

    public static void clearPendantVoluntaryTransform(UUID playerId) {
        PENDANT_VOLUNTARY_GRANTS.remove(playerId);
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
            if (!checkAndConsumeManualTransformPermission(player)) {
                return false;
            }
            PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
            if (prog.hasAbility(WerewolfSkills.DIRE_FORM) && player.getRandom().nextInt(5) == 0) {
                return transformToDire(player);
            }
            return transformToWolf(player);
        }
    }

    /**
     * Toggles between human form and dire form for werewolves. Server-only.
     */
    public static boolean toggleDireForm(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return false;
        }

        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
            return revertToHuman(player);
        } else {
            if (!checkAndConsumeManualTransformPermission(player)) {
                return false;
            }
            return transformToDire(player);
        }
    }

    private static boolean checkAndConsumeManualTransformPermission(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        boolean isNight = player.level() instanceof ServerLevel serverLevel
                && MoonPhaseHelper.isNight(serverLevel.getOverworldClockTime());
        boolean hasVoluntary = prog.hasAbility(WerewolfSkills.VOLUNTARY_SHAPESHIFTER);
        boolean hasGrant = PENDANT_VOLUNTARY_GRANTS.contains(player.getUUID());

        if (!TransformationRules.canManualTransform(player.isCreative(), prog.getLevel(), isNight, hasVoluntary, hasGrant)) {
            player.sendSystemMessage(Component.translatable("message.nocturna.transform.locked"), true);
            return false;
        }

        // Consume pendant grant only if it was actually needed
        if (hasGrant && !TransformationRules.canManualTransform(player.isCreative(), prog.getLevel(), isNight, hasVoluntary, false)) {
            PENDANT_VOLUNTARY_GRANTS.remove(player.getUUID());
        }
        return true;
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

        // Clean up Dire form if switching directly
        removeDireFormModifiers(player);

        // Strip armor and enforce Wolf Form hand limits in Survival/Adventure
        if (!player.isCreative()) {
            stripEquipmentOnTransform(player, NocturnaConstants.FORM_WEREWOLF_WOLF);
        }
        autoEquipWolfArmor(player);

        // Apply attribute modifiers
        applyWolfFormModifiers(player);
        player.heal((float) NocturnaConstants.WOLF_FORM_HEALTH_BONUS);

        // Update transformation attachment
        player.setData(ModAttachments.TRANSFORMATION, trans.withForm(NocturnaConstants.FORM_WEREWOLF_WOLF));
        cz.wolfyr.nocturna.core.skill.SkillService.applyPassiveModifiers(player);
        syncLunarModifiers(player);
        player.refreshDimensions();
        return true;
    }

    /**
     * Transforms the player into Dire Form and applies attribute modifiers.
     */
    public static boolean transformToDire(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return false;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (!prog.hasAbility(WerewolfSkills.DIRE_FORM)) {
            return false;
        }
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
            return true;
        }

        // Clean up Wolf form if switching directly
        removeWolfFormModifiers(player);

        // Strip armor and enforce Dire Form hand limits in Survival/Adventure
        if (!player.isCreative()) {
            stripEquipmentOnTransform(player, NocturnaConstants.FORM_WEREWOLF_DIRE);
        }

        // Apply Dire Form attribute modifiers
        applyDireFormModifiers(player);
        player.heal((float) NocturnaConstants.DIRE_FORM_HEALTH_BONUS);

        // Update transformation attachment
        player.setData(ModAttachments.TRANSFORMATION, trans.withForm(NocturnaConstants.FORM_WEREWOLF_DIRE));
        cz.wolfyr.nocturna.core.skill.SkillService.applyPassiveModifiers(player);
        syncLunarModifiers(player);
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
            removeDireFormModifiers(player);
            removeLunarModifiers(player);
            player.refreshDimensions();
            return true;
        }

        if (TransformationRules.shouldUnEquipWolfArmorOnFormChange(trans.getActiveFormId(), NocturnaConstants.FORM_HUMAN)) {
            unequipWolfArmor(player);
        }

        removeWolfFormModifiers(player);
        removeDireFormModifiers(player);
        removeLunarModifiers(player);
        player.setData(ModAttachments.TRANSFORMATION, trans.withForm(NocturnaConstants.FORM_HUMAN));
        cz.wolfyr.nocturna.core.skill.SkillService.applyPassiveModifiers(player);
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

        AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.removeModifier(NocturnaConstants.MODIFIER_WOLF_ARMOR);
        }
    }

    /**
     * Synchronizes lunar (full moon) and daylight attribute modifiers for transformed werewolves.
     */
    public static LunarModifierRules.LunarFormState syncLunarModifiers(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        boolean isOverworld = player.level().dimension() == Level.OVERWORLD;
        long dayTime = player.level().getOverworldClockTime();
        long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
        int moonPhase = (int) Math.floorMod(currentDay, 8L);

        LunarModifierRules.LunarFormState state = LunarModifierRules.evaluateState(
                trans.getActiveFormId(),
                isOverworld,
                dayTime,
                moonPhase,
                player.isCreative()
        );

        switch (state) {
            case FULL_MOON_APEX -> {
                setOrUpdateTransientModifier(
                        player.getAttribute(Attributes.ATTACK_DAMAGE),
                        NocturnaConstants.MODIFIER_LUNAR_DAMAGE,
                        NocturnaConstants.LUNAR_FULL_MOON_DAMAGE_BONUS,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                );
                setOrUpdateTransientModifier(
                        player.getAttribute(Attributes.MOVEMENT_SPEED),
                        NocturnaConstants.MODIFIER_LUNAR_SPEED,
                        NocturnaConstants.LUNAR_FULL_MOON_SPEED_BONUS,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                );
                setOrUpdateTransientModifier(
                        player.getAttribute(Attributes.MAX_HEALTH),
                        NocturnaConstants.MODIFIER_LUNAR_HEALTH,
                        NocturnaConstants.LUNAR_FULL_MOON_HEALTH_BONUS,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                );
            }
            case DAYLIGHT_WEAKENED -> {
                removeHealthModifierSafe(player, NocturnaConstants.MODIFIER_LUNAR_HEALTH);
                setOrUpdateTransientModifier(
                        player.getAttribute(Attributes.ATTACK_DAMAGE),
                        NocturnaConstants.MODIFIER_LUNAR_DAMAGE,
                        NocturnaConstants.LUNAR_DAYLIGHT_DAMAGE_PENALTY,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                );
                setOrUpdateTransientModifier(
                        player.getAttribute(Attributes.MOVEMENT_SPEED),
                        NocturnaConstants.MODIFIER_LUNAR_SPEED,
                        NocturnaConstants.LUNAR_DAYLIGHT_SPEED_PENALTY,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                );
            }
            case NEUTRAL -> removeLunarModifiers(player);
        }
        return state;
    }

    /**
     * Removes all lunar/daylight attribute modifiers and clamps health if max health decreased.
     */
    public static void removeLunarModifiers(ServerPlayer player) {
        removeHealthModifierSafe(player, NocturnaConstants.MODIFIER_LUNAR_HEALTH);

        AttributeInstance damageAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.removeModifier(NocturnaConstants.MODIFIER_LUNAR_DAMAGE);
        }

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(NocturnaConstants.MODIFIER_LUNAR_SPEED);
        }
    }

    private static void removeHealthModifierSafe(ServerPlayer player, Identifier modifierId) {
        AttributeInstance healthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null && healthAttr.hasModifier(modifierId)) {
            healthAttr.removeModifier(modifierId);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private static void setOrUpdateTransientModifier(
            AttributeInstance attr,
            Identifier id,
            double amount,
            AttributeModifier.Operation operation
    ) {
        if (attr == null) {
            return;
        }
        AttributeModifier existing = attr.getModifier(id);
        if (existing != null && Double.compare(existing.amount(), amount) == 0 && existing.operation() == operation) {
            return;
        }
        if (existing != null) {
            attr.removeModifier(id);
        }
        attr.addTransientModifier(new AttributeModifier(id, amount, operation));
    }

    public static void syncWolfArmorAttribute(ServerPlayer player) {
        AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
        if (armorAttr == null) {
            return;
        }
        armorAttr.removeModifier(NocturnaConstants.MODIFIER_WOLF_ARMOR);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)
                && isWolfFormArmor(player.getItemBySlot(EquipmentSlot.CHEST))) {
            armorAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_WOLF_ARMOR,
                    NocturnaConstants.WOLF_ARMOR_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    public static void unequipWolfArmor(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (isWolfFormArmor(chest)) {
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            moveOrDropItem(player, chest);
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

        syncWolfArmorAttribute(player);
    }

    /**
     * Removes Dire Form attribute modifiers and Hunger effect cleanly.
     */
    public static void removeDireFormModifiers(ServerPlayer player) {
        AttributeInstance healthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_HEALTH);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }

        AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_ARMOR);
        }

        AttributeInstance damageAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_DAMAGE);
        }

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_SPEED);
        }

        AttributeInstance kbAttr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null) {
            kbAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_KNOCKBACK);
        }

        AttributeInstance rangeAttr = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (rangeAttr != null) {
            rangeAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_CROUCH_RANGE);
        }

        AttributeInstance attackSpeedAttr = player.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeedAttr != null) {
            attackSpeedAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_ATTACK_SPEED);
        }

        if (player.hasEffect(MobEffects.HUNGER)) {
            player.removeEffect(MobEffects.HUNGER);
        }
    }

    public static void applyDireFormModifiers(ServerPlayer player) {
        AttributeInstance healthAttr = player.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_HEALTH);
            healthAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_DIRE_HEALTH,
                    NocturnaConstants.DIRE_FORM_HEALTH_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        AttributeInstance armorAttr = player.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            armorAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_ARMOR);
            armorAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_DIRE_ARMOR,
                    NocturnaConstants.DIRE_FORM_ARMOR_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        AttributeInstance damageAttr = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_DAMAGE);
            damageAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_DIRE_DAMAGE,
                    NocturnaConstants.DIRE_FORM_DAMAGE_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_SPEED);
            speedAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_DIRE_SPEED,
                    NocturnaConstants.DIRE_FORM_SPEED_BONUS,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE
            ));
        }

        AttributeInstance kbAttr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbAttr != null) {
            kbAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_KNOCKBACK);
            kbAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_DIRE_KNOCKBACK,
                    NocturnaConstants.DIRE_FORM_KNOCKBACK_BONUS,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }

        AttributeInstance attackSpeedAttr = player.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeedAttr != null) {
            attackSpeedAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_ATTACK_SPEED);
            attackSpeedAttr.addTransientModifier(new AttributeModifier(
                    NocturnaConstants.MODIFIER_DIRE_ATTACK_SPEED,
                    NocturnaConstants.DIRE_FORM_ATTACK_SPEED_MODIFIER,
                    AttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    private static final Map<UUID, Integer> skyStareTicks = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> howlCooldown = new ConcurrentHashMap<>();

    /**
     * Ticks periodic effects for Dire Form (Hunger).
     * Werewolf passive regeneration is handled authoritatively in SkillService.tickPassiveEffects (+1 tier).
     */
    public static void tickDireFormEffects(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
            // Apply periodic hunger (Hunger I every 80 ticks for 100 ticks, not resetting every single tick)
            if (player.tickCount % 80 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 0, true, false, true));
            }
        }
    }

    /**
     * Updates attack reach penalty when crouching in Dire Form (menší dosah o 10% při útoku tlamou na čtyřech).
     */
    public static void updateDireCrouchReach(ServerPlayer player) {
        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        AttributeInstance rangeAttr = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (rangeAttr != null) {
            boolean isDireCrouching = trans != null
                    && trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)
                    && player.isCrouching();

            if (isDireCrouching) {
                if (!rangeAttr.hasModifier(NocturnaConstants.MODIFIER_DIRE_CROUCH_RANGE)) {
                    rangeAttr.addTransientModifier(new AttributeModifier(
                            NocturnaConstants.MODIFIER_DIRE_CROUCH_RANGE,
                            NocturnaConstants.DIRE_CROUCH_RANGE_PENALTY,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE
                    ));
                }
            } else {
                if (rangeAttr.hasModifier(NocturnaConstants.MODIFIER_DIRE_CROUCH_RANGE)) {
                    rangeAttr.removeModifier(NocturnaConstants.MODIFIER_DIRE_CROUCH_RANGE);
                }
            }
        }
    }

    /**
     * Checks if a Dire Form werewolf player stares up at the night sky for 3 seconds (60 ticks).
     * If so, plays a howling sound and broadcasts a HowlAnimationPayload to all tracking clients.
     */
    public static void tickDireFormSkyStare(ServerPlayer player) {
        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        if (trans == null || !trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
            skyStareTicks.remove(player.getUUID());
            howlCooldown.remove(player.getUUID());
            return;
        }

        UUID uuid = player.getUUID();
        int cd = howlCooldown.getOrDefault(uuid, 0);
        if (cd > 0) {
            howlCooldown.put(uuid, cd - 1);
            skyStareTicks.remove(uuid);
            return;
        }

        boolean isNight = player.level().getSkyDarken() >= 4;
        boolean canSeeSky = player.level().canSeeSky(player.blockPosition().above(2));
        boolean lookingAtSky = player.getXRot() <= -45.0F;

        if (isNight && canSeeSky && lookingAtSky) {
            int ticks = skyStareTicks.getOrDefault(uuid, 0) + 1;
            if (ticks >= 60) {
                triggerDireHowl(player);
                skyStareTicks.remove(uuid);
                howlCooldown.put(uuid, 200); // 10s cooldown before staring can trigger another howl
            } else {
                skyStareTicks.put(uuid, ticks);
            }
        } else {
            skyStareTicks.remove(uuid);
        }
    }

    /**
     * Executes the Dire Form howl: plays custom deep guttural howl sound to nearby entities and sends animation packet to clients.
     */
    public static void triggerDireHowl(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                cz.wolfyr.nocturna.core.sound.ModSounds.WEREWOLF_DIRE_HOWL.value(),
                SoundSource.PLAYERS, 3.0F, 0.85F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HowlAnimationPayload(player.getId()));
    }

    /**
     * Strips armor (with ~5% durability damage) and enforces hand restrictions when transforming
     * in Survival/Adventure mode.
     */
    public static void stripEquipmentOnTransform(ServerPlayer player, Identifier targetForm) {
        EquipmentSlot[] armorSlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        for (EquipmentSlot slot : armorSlots) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!armor.isEmpty()) {
                boolean wolfArmor = isWolfFormArmor(armor);
                if (TransformationRules.isArmorAllowedInForm(targetForm, slot, wolfArmor)) {
                    continue;
                }
                player.setItemSlot(slot, ItemStack.EMPTY);
                if (wolfArmor && slot == EquipmentSlot.CHEST) {
                    // Unequip wolf_armor without 5% transformation stress penalty
                    moveOrDropItem(player, armor);
                    continue;
                }
                if (armor.isDamageableItem()) {
                    int dmg = TransformationRules.calculateArmorStripDamage(armor.getMaxDamage());
                    int newDamage = armor.getDamageValue() + dmg;
                    if (newDamage >= armor.getMaxDamage()) {
                        // Armor broke from transformation stress
                        continue;
                    }
                    armor.setDamageValue(newDamage);
                }
                moveOrDropItem(player, armor);
            }
        }

        if (NocturnaConstants.FORM_WEREWOLF_WOLF.equals(targetForm)) {
            ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);
            if (!offhand.isEmpty()) {
                player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                moveOrDropItem(player, offhand);
            }
        } else if (NocturnaConstants.FORM_WEREWOLF_DIRE.equals(targetForm)) {
            for (EquipmentSlot hand : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack held = player.getItemBySlot(hand);
                if (!held.isEmpty() && !isAllowedInDireHand(held)) {
                    player.setItemSlot(hand, ItemStack.EMPTY);
                    player.drop(held, false);
                }
            }
        }
    }

    /**
     * Automatically equips Wolf Armor from the player's inventory when entering Wolf Form.
     */
    public static void autoEquipWolfArmor(ServerPlayer player) {
        if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            return;
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (isWolfFormArmor(stack)) {
                ItemStack toEquip = stack.copyWithCount(1);
                stack.shrink(1);
                player.setItemSlot(EquipmentSlot.CHEST, toEquip);
                syncWolfArmorAttribute(player);
                player.level().playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_WOLF.value(),
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
        }
    }

    public static boolean isAllowedInDireHand(ItemStack stack) {
        return stack.has(DataComponents.FOOD)
                || stack.is(cz.wolfyr.nocturna.core.item.ModItems.MOON_PENDANT.get());
    }

    public static void moveOrDropItem(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /**
     * Clears transient timers when a player disconnects or dies.
     */
    public static void clearPlayerTransientData(ServerPlayer player) {
        skyStareTicks.remove(player.getUUID());
        howlCooldown.remove(player.getUUID());
        PENDANT_VOLUNTARY_GRANTS.remove(player.getUUID());
    }

    private TransformationManager() {}
}
