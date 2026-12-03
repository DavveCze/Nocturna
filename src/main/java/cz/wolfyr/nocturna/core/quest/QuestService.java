package cz.wolfyr.nocturna.core.quest;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests.TransformationOrigin;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.codex.CodexPageDefinition;
import cz.wolfyr.nocturna.core.codex.CodexPageRegistry;
import cz.wolfyr.nocturna.core.codex.CodexPageRules;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.karma.KarmaRules;
import cz.wolfyr.nocturna.core.skill.SkillService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Server-authoritative service for managing player karma, quest progression,
 * karma branch switching, and hidden passive selection.
 */
public final class QuestService {

    public static final Identifier PASSIVE_BEASTLESS = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "beastless");
    public static final Identifier PASSIVE_CAMOUFLAGE = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "camouflage");
    public static final Identifier PASSIVE_CARNAGE = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "carnage");
    public static final Identifier PASSIVE_BLOODPACT = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bloodpact");

    private static final int CAMOUFLAGE_COMBAT_COOLDOWN_TICKS = 100; // 5 seconds
    private static final Identifier WEREWOLF_BITE_TRANSFORM_ID = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "bite_transform");
    private static final Identifier WEREWOLF_VOLUNTARY_TRANSFORM_ID = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "voluntary_transform");
    private static final Identifier WEREWOLF_I_NEED_MORE_FOOD_ID = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "i_need_more_food");
    private static final TagKey<EntityType<?>> LIVESTOCK_QUEST_TARGETS_TAG =
            TagKey.create(Registries.ENTITY_TYPE, NocturnaConstants.TAG_LIVESTOCK_QUEST_TARGETS);

    private static final Map<Identifier, List<QuestDefinition>> ARCHETYPE_QUESTS = new ConcurrentHashMap<>();
    private static final Map<Identifier, QuestDefinition> QUESTS_BY_ID = new ConcurrentHashMap<>();

    private QuestService() {}

    public static void registerArchetypeQuests(Identifier archetypeId, List<QuestDefinition> quests) {
        Objects.requireNonNull(archetypeId, "archetypeId cannot be null");
        Objects.requireNonNull(quests, "quests cannot be null");
        validateQuestGraph(archetypeId, quests, QUESTS_BY_ID);

        List<QuestDefinition> previous = ARCHETYPE_QUESTS.put(archetypeId, List.copyOf(quests));
        if (previous != null) {
            for (QuestDefinition oldDef : previous) {
                QUESTS_BY_ID.remove(oldDef.id(), oldDef);
            }
        }
        for (QuestDefinition def : quests) {
            QUESTS_BY_ID.put(def.id(), def);
        }
    }

    /**
     * Validates a quest list for duplicate IDs, missing prerequisites, and dependency cycles.
     */
    public static void validateQuestGraph(Identifier archetypeId, List<QuestDefinition> quests) {
        validateQuestGraph(archetypeId, quests, Map.of());
    }

    private static void validateQuestGraph(
            Identifier archetypeId,
            List<QuestDefinition> quests,
            Map<Identifier, QuestDefinition> existingGlobal
    ) {
        Map<Identifier, QuestDefinition> localById = new LinkedHashMap<>();
        for (QuestDefinition def : quests) {
            if (!archetypeId.equals(def.archetypeId())) {
                throw new IllegalArgumentException(
                        "Quest " + def.id() + " has archetypeId " + def.archetypeId() + " but was registered under " + archetypeId
                );
            }
            if (localById.put(def.id(), def) != null) {
                throw new IllegalArgumentException("Duplicate quest ID: " + def.id());
            }
            QuestDefinition existing = existingGlobal.get(def.id());
            if (existing != null && !archetypeId.equals(existing.archetypeId())) {
                throw new IllegalArgumentException(
                        "Duplicate quest ID across archetypes: " + def.id() + " (existing: " + existing.archetypeId() + ")"
                );
            }
        }

        for (QuestDefinition def : quests) {
            for (Identifier prereq : def.prerequisites()) {
                if (!localById.containsKey(prereq)) {
                    QuestDefinition external = existingGlobal.get(prereq);
                    if (external == null || archetypeId.equals(external.archetypeId())) {
                        throw new IllegalArgumentException(
                                "Quest " + def.id() + " references unknown prerequisite: " + prereq
                        );
                    }
                }
            }
        }

        Map<Identifier, Integer> visitState = new HashMap<>(); // 0 = unvisited, 1 = visiting, 2 = visited
        for (Identifier questId : localById.keySet()) {
            if (visitState.getOrDefault(questId, 0) == 0) {
                detectCycle(questId, localById, visitState);
            }
        }
    }

    private static void detectCycle(
            Identifier currentId,
            Map<Identifier, QuestDefinition> localById,
            Map<Identifier, Integer> visitState
    ) {
        visitState.put(currentId, 1);
        QuestDefinition def = localById.get(currentId);
        if (def != null) {
            for (Identifier prereq : def.prerequisites()) {
                if (!localById.containsKey(prereq)) {
                    continue;
                }
                int state = visitState.getOrDefault(prereq, 0);
                if (state == 1) {
                    throw new IllegalArgumentException("Cycle detected in quest prerequisites involving: " + prereq);
                }
                if (state == 0) {
                    detectCycle(prereq, localById, visitState);
                }
            }
        }
        visitState.put(currentId, 2);
    }

    public static List<QuestDefinition> getQuestsForArchetype(Identifier archetypeId) {
        return ARCHETYPE_QUESTS.getOrDefault(archetypeId, List.of());
    }

    public static Optional<QuestDefinition> getQuest(Identifier questId) {
        return Optional.ofNullable(QUESTS_BY_ID.get(questId));
    }

    public static void adjustKarma(ServerPlayer player, int delta) {
        if (delta == 0) {
            return;
        }
        PlayerQuests current = player.getData(ModAttachments.QUESTS);
        int nextKarma = KarmaRules.applyDelta(current.getKarma(), delta);
        if (nextKarma != current.getKarma()) {
            PlayerQuests updated = current.withKarma(nextKarma);
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            Identifier archetypeId = trans.getArchetypeId().orElse(NocturnaConstants.ARCHETYPE_WEREWOLF);
            List<CodexPageDefinition> unlockedAtAlignment = CodexPageRules.getUnlockedPages(
                    CodexPageRegistry.getPagesForArchetype(archetypeId),
                    updated.getCompletedQuests(),
                    updated.getAlignment(),
                    updated.getUnlockedCodexPages()
            );
            List<Identifier> pageIds = unlockedAtAlignment.stream().map(CodexPageDefinition::id).toList();
            updated = updated.withUnlockedCodexPages(pageIds);

            player.setData(ModAttachments.QUESTS, updated);
            player.syncData(ModAttachments.QUESTS);
        }
    }

    public static boolean isQuestAvailable(ServerPlayer player, Identifier questId) {
        Optional<QuestDefinition> defOpt = getQuest(questId);
        if (defOpt.isEmpty()) {
            return false;
        }
        QuestDefinition def = defOpt.get();
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        return canProgressQuest(def, state, trans, getQuestsForArchetype(def.archetypeId()));
    }

    public static boolean incrementProgress(ServerPlayer player, Identifier questId, int amount) {
        if (amount <= 0) {
            return false;
        }
        Optional<QuestDefinition> defOpt = getQuest(questId);
        if (defOpt.isEmpty()) {
            return false;
        }
        QuestDefinition def = defOpt.get();
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!canProgressQuest(def, state, trans, getQuestsForArchetype(def.archetypeId()))) {
            return false;
        }
        if (def.requiredAlignment().isPresent() && state.getLockedBranch().isEmpty()) {
            state = state.withLockedBranch(Optional.of(def.requiredAlignment().get()));
        }

        int nextCount = state.getProgress(questId) + amount;
        if (nextCount >= def.targetCount()) {
            player.setData(ModAttachments.QUESTS, state);
            return completeQuest(player, questId);
        } else {
            player.setData(ModAttachments.QUESTS, state.withProgress(questId, nextCount));
            player.syncData(ModAttachments.QUESTS);
            return false;
        }
    }

    private static boolean isAllowedLivestockTarget(Identifier entityTypeId) {
        if (entityTypeId == null) {
            return false;
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entityTypeId)
                .map(type -> BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(LIVESTOCK_QUEST_TARGETS_TAG))
                .orElse(false);
    }

    public static int countValidBredLivestockTypes(PlayerQuests state, Predicate<Identifier> isAllowedType) {
        Objects.requireNonNull(state, "state cannot be null");
        Objects.requireNonNull(isAllowedType, "isAllowedType cannot be null");
        int count = 0;
        for (Identifier id : state.getBredLivestockTypes()) {
            if (isAllowedType.test(id)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Aligns an incomplete unique-livestock quest counter with the intersection
     * of stored {@code bred_livestock_types} and currently allowed species.
     * Never revokes already completed quests or rewards.
     */
    public static PlayerQuests reconcileUniqueBredLivestockProgress(
            PlayerQuests state,
            QuestDefinition def,
            Predicate<Identifier> isAllowedType
    ) {
        Objects.requireNonNull(state, "state cannot be null");
        Objects.requireNonNull(def, "def cannot be null");
        Objects.requireNonNull(isAllowedType, "isAllowedType cannot be null");
        if (state.isCompleted(def.id())) {
            return state;
        }
        int validCount = countValidBredLivestockTypes(state, isAllowedType);
        int clampedProgress = Math.min(validCount, def.targetCount());
        if (state.getProgress(def.id()) != clampedProgress) {
            return state.withProgress(def.id(), clampedProgress);
        }
        return state;
    }

    public static void reconcileUniqueBredLivestockProgress(ServerPlayer player) {
        Optional<QuestDefinition> defOpt = getQuest(WEREWOLF_I_NEED_MORE_FOOD_ID);
        if (defOpt.isEmpty()) {
            return;
        }
        QuestDefinition def = defOpt.get();
        PlayerQuests current = player.getData(ModAttachments.QUESTS);
        if (current.isCompleted(def.id())) {
            return;
        }
        PlayerQuests reconciled = reconcileUniqueBredLivestockProgress(current, def, QuestService::isAllowedLivestockTarget);
        if (reconciled != current) {
            player.setData(ModAttachments.QUESTS, reconciled);
            int validCount = countValidBredLivestockTypes(reconciled, QuestService::isAllowedLivestockTarget);
            if (validCount >= def.targetCount() && completeQuest(player, def.id())) {
                return;
            }
            player.syncData(ModAttachments.QUESTS);
        } else {
            int validCount = countValidBredLivestockTypes(current, QuestService::isAllowedLivestockTarget);
            if (validCount >= def.targetCount()) {
                completeQuest(player, def.id());
            }
        }
    }

    public static boolean recordUniqueBredLivestock(ServerPlayer player, Identifier questId, Identifier entityTypeId) {
        Optional<QuestDefinition> defOpt = getQuest(questId);
        if (defOpt.isEmpty()) {
            return false;
        }
        QuestDefinition def = defOpt.get();
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerQuests reconciled = reconcileUniqueBredLivestockProgress(state, def, QuestService::isAllowedLivestockTarget);
        PlayerQuests nextState = applyUniqueBredLivestock(
                reconciled, def, trans, getQuestsForArchetype(def.archetypeId()), entityTypeId, QuestService::isAllowedLivestockTarget
        );
        if (nextState == state) {
            return false;
        }
        if (countValidBredLivestockTypes(nextState, QuestService::isAllowedLivestockTarget) >= def.targetCount()) {
            player.setData(ModAttachments.QUESTS, nextState);
            return completeQuest(player, questId);
        } else {
            player.setData(ModAttachments.QUESTS, nextState);
            player.syncData(ModAttachments.QUESTS);
            return false;
        }
    }

    /**
     * Pure state transition for unique livestock breeding progress.
     * Returns the original {@code state} instance if the entity type is disallowed,
     * duplicated, or the quest cannot progress.
     */
    public static PlayerQuests applyUniqueBredLivestock(
            PlayerQuests state,
            QuestDefinition def,
            PlayerTransformation trans,
            List<QuestDefinition> archetypeQuests,
            Identifier entityTypeId,
            boolean isAllowedType
    ) {
        return applyUniqueBredLivestock(
                state,
                def,
                trans,
                archetypeQuests,
                entityTypeId,
                id -> isAllowedType
        );
    }

    public static PlayerQuests applyUniqueBredLivestock(
            PlayerQuests state,
            QuestDefinition def,
            PlayerTransformation trans,
            List<QuestDefinition> archetypeQuests,
            Identifier entityTypeId,
            Predicate<Identifier> isAllowedType
    ) {
        if (entityTypeId == null || !isAllowedType.test(entityTypeId)) {
            return state;
        }
        if (!canProgressQuest(def, state, trans, archetypeQuests)) {
            return state;
        }
        if (state.getBredLivestockTypes().contains(entityTypeId)) {
            return state;
        }
        PlayerQuests updated = state;
        if (def.requiredAlignment().isPresent() && updated.getLockedBranch().isEmpty()) {
            updated = updated.withLockedBranch(Optional.of(def.requiredAlignment().get()));
        }
        updated = updated.withBredLivestockType(entityTypeId);
        int uniqueCount = countValidBredLivestockTypes(updated, isAllowedType);
        if (uniqueCount < def.targetCount()) {
            updated = updated.withProgress(def.id(), uniqueCount);
        }
        return updated;
    }

    public static boolean resetProgress(ServerPlayer player, Identifier questId) {
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        if (state.isCompleted(questId) || state.getProgress(questId) <= 0) {
            return false;
        }
        player.setData(ModAttachments.QUESTS, state.withProgress(questId, 0));
        player.syncData(ModAttachments.QUESTS);
        return true;
    }

    public static boolean completeQuest(ServerPlayer player, Identifier questId) {
        Optional<QuestDefinition> defOpt = getQuest(questId);
        if (defOpt.isEmpty()) {
            return false;
        }
        QuestDefinition def = defOpt.get();
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!canProgressQuest(def, state, trans, getQuestsForArchetype(def.archetypeId()))) {
            return false;
        }
        if (def.requiredAlignment().isPresent() && state.getLockedBranch().isEmpty()) {
            state = state.withLockedBranch(Optional.of(def.requiredAlignment().get()));
        }

        PlayerQuests updatedQuests = state.withCompletedQuest(questId);
        List<CodexPageDefinition> newlyUnlocked = CodexPageRules.getNewlyUnlockedPages(
                CodexPageRegistry.getPagesForArchetype(def.archetypeId()),
                state.getCompletedQuests(),
                updatedQuests.getCompletedQuests(),
                updatedQuests.getAlignment(),
                updatedQuests.getUnlockedCodexPages()
        );
        if (!newlyUnlocked.isEmpty()) {
            updatedQuests = updatedQuests.withUnlockedCodexPages(
                    newlyUnlocked.stream().map(CodexPageDefinition::id).toList()
            );
        }

        player.setData(ModAttachments.QUESTS, updatedQuests);
        player.syncData(ModAttachments.QUESTS);

        if (def.xpReward() > 0 || def.skillPointReward() > 0) {
            PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
            PlayerProgression updatedProg = prog.addExperience(def.xpReward());
            if (def.skillPointReward() > 0) {
                updatedProg = updatedProg.withSkillPoints(updatedProg.getSkillPoints() + def.skillPointReward());
            }
            player.setData(ModAttachments.PROGRESSION, updatedProg);
            player.syncData(ModAttachments.PROGRESSION);
        }

        player.sendSystemMessage(
                Component.translatable(
                        "message.nocturna.quest.completed",
                        Component.translatable("quest.nocturna." + questId.getPath() + ".title")
                ),
                false
        );

        for (CodexPageDefinition page : newlyUnlocked) {
            player.sendSystemMessage(
                    Component.translatable(
                            "message.nocturna.codex.page_unlocked",
                            Component.translatable(page.titleKey())
                    ),
                    false
            );
        }
        return true;
    }

    public static void recordFirstTransformationMilestone(ServerPlayer player, TransformationOrigin origin) {
        Objects.requireNonNull(origin, "origin cannot be null");
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        if (state.getFirstTransformationOrigin().isEmpty()) {
            player.setData(ModAttachments.QUESTS, state.withFirstTransformationOrigin(Optional.of(origin)));
            player.syncData(ModAttachments.QUESTS);
        }
        evaluateWerewolfMilestones(player);
    }

    public record MilestoneEvaluationResult(
            PlayerQuests quests,
            int xpAwarded,
            int skillPointsAwarded,
            Optional<Identifier> completedQuestId
    ) {}

    public static void evaluateWerewolfMilestones(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        MilestoneEvaluationResult preview = evaluateWerewolfMilestones(state, trans);
        if (preview.completedQuestId().isPresent()) {
            completeQuest(player, preview.completedQuestId().get());
        }
    }

    /**
     * Pure, idempotent evaluation of achieved werewolf first-transformation milestones.
     * Grants rewards only when the corresponding quest is eligible and not yet completed.
     */
    public static MilestoneEvaluationResult evaluateWerewolfMilestones(PlayerQuests state, PlayerTransformation trans) {
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return new MilestoneEvaluationResult(state, 0, 0, Optional.empty());
        }
        Optional<TransformationOrigin> originOpt = state.getFirstTransformationOrigin();
        if (originOpt.isEmpty()) {
            return new MilestoneEvaluationResult(state, 0, 0, Optional.empty());
        }
        Identifier targetQuestId = switch (originOpt.get()) {
            case BITE -> WEREWOLF_BITE_TRANSFORM_ID;
            case ELIXIR -> WEREWOLF_VOLUNTARY_TRANSFORM_ID;
            case LEGACY_RECOVERY -> null;
        };
        if (targetQuestId == null) {
            return new MilestoneEvaluationResult(state, 0, 0, Optional.empty());
        }
        Optional<QuestDefinition> defOpt = getQuest(targetQuestId);
        if (defOpt.isEmpty()) {
            return new MilestoneEvaluationResult(state, 0, 0, Optional.empty());
        }
        QuestDefinition def = defOpt.get();
        if (!canProgressQuest(def, state, trans, getQuestsForArchetype(def.archetypeId()))) {
            return new MilestoneEvaluationResult(state, 0, 0, Optional.empty());
        }
        PlayerQuests updated = state.withCompletedQuest(targetQuestId);
        return new MilestoneEvaluationResult(updated, def.xpReward(), def.skillPointReward(), Optional.of(targetQuestId));
    }

    public static void migrateLegacyWerewolfState(ServerPlayer player) {
        PlayerQuests current = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerQuests migrated = migrateLegacyWerewolfState(current, trans);
        if (migrated != current) {
            player.setData(ModAttachments.QUESTS, migrated);
            player.syncData(ModAttachments.QUESTS);
        }
    }

    /**
     * Migrates existing werewolf players who lack a recorded first-transformation origin
     * and have not completed either origin quest to {@link TransformationOrigin#LEGACY_RECOVERY}.
     * Never guesses bite/elixir and never touches other archetypes.
     */
    public static PlayerQuests migrateLegacyWerewolfState(PlayerQuests state, PlayerTransformation trans) {
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return state;
        }
        if (state.getFirstTransformationOrigin().isPresent()) {
            return state;
        }
        if (state.isCompleted(WEREWOLF_BITE_TRANSFORM_ID) || state.isCompleted(WEREWOLF_VOLUNTARY_TRANSFORM_ID)) {
            return state;
        }
        return state.withFirstTransformationOrigin(Optional.of(TransformationOrigin.LEGACY_RECOVERY));
    }

    public static void switchKarmaBranch(ServerPlayer player) {
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        List<QuestDefinition> archetypeQuests = trans.getArchetypeId()
                .map(QuestService::getQuestsForArchetype)
                .orElse(List.of());
        if (!canSwitchKarmaBranch(state, archetypeQuests)) {
            return;
        }
        KarmaAlignment current = state.getAlignment();
        player.setData(ModAttachments.QUESTS, state.withLockedBranch(Optional.of(current)));
        player.syncData(ModAttachments.QUESTS);
        player.sendSystemMessage(
                Component.translatable("message.nocturna.quest.branch_switched",
                        Component.translatable("karma.nocturna.alignment." + current.id())),
                false
        );
    }

    public static boolean canSwitchKarmaBranch(PlayerQuests state, List<QuestDefinition> archetypeQuests) {
        if (QuestVisibilityRules.hasCompletedTerminalKarmaQuest(archetypeQuests, state.getCompletedQuests())) {
            return false;
        }
        KarmaAlignment current = state.getAlignment();
        return state.getLockedBranch().isPresent() && state.getLockedBranch().get() != current;
    }

    public static boolean selectHiddenPassive(ServerPlayer player, Identifier passiveId) {
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        boolean eligible = false;
        for (Identifier completedId : state.getCompletedQuests()) {
            Optional<QuestDefinition> def = getQuest(completedId);
            if (def.isPresent() && def.get().hiddenPassiveChoices().contains(passiveId)) {
                eligible = true;
                break;
            }
        }
        if (!eligible) {
            return false;
        }
        player.setData(ModAttachments.QUESTS, state.withActiveHiddenPassive(Optional.of(passiveId)));
        player.syncData(ModAttachments.QUESTS);
        SkillService.applyPassiveModifiers(player);
        player.sendSystemMessage(
                Component.translatable(
                        "message.nocturna.quest.passive_selected",
                        Component.translatable("passive.nocturna." + passiveId.getPath() + ".name")
                ),
                false
        );
        return true;
    }

    /**
     * Returns true if the player has CAMOUFLAGE active, is in HUMAN form,
     * and has not attacked any entity recently. Prepared for future Hunter AI.
     */
    public static boolean isCamouflaged(Player player) {
        PlayerQuests quests = player.getExistingDataOrNull(ModAttachments.QUESTS);
        if (quests == null || !quests.getActiveHiddenPassive().map(PASSIVE_CAMOUFLAGE::equals).orElse(false)) {
            return false;
        }
        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        if (trans == null || !trans.isHuman()) {
            return false;
        }
        int lastAttack = player.getLastHurtMobTimestamp();
        return lastAttack <= 0 || (player.tickCount - lastAttack) > CAMOUFLAGE_COMBAT_COOLDOWN_TICKS;
    }

    public static boolean canProgressQuest(
            QuestDefinition def,
            PlayerQuests state,
            PlayerTransformation trans,
            List<QuestDefinition> archetypeQuests
    ) {
        if (state.isCompleted(def.id())) {
            return false;
        }
        boolean archetypeMatches = trans.isArchetype(def.archetypeId())
                || (def.allowWithoutArchetype() && trans.getArchetypeId().isEmpty());
        if (!archetypeMatches) {
            return false;
        }
        if (!QuestVisibilityRules.arePrerequisitesMet(def, archetypeQuests, state)) {
            return false;
        }
        if (QuestVisibilityRules.isChoiceGroupSatisfied(def, archetypeQuests, state)) {
            return false;
        }
        if (def.requiredAlignment().isPresent()
                && QuestVisibilityRules.hasCompletedTerminalKarmaQuest(archetypeQuests, state.getCompletedQuests())) {
            return false;
        }
        if (isSuspended(def, state)) {
            return false;
        }
        if (def.requiredAlignment().isPresent() && state.getLockedBranch().isEmpty()) {
            return def.requiredAlignment().get() == state.getAlignment();
        }
        return true;
    }

    public static boolean isSuspended(QuestDefinition def, PlayerQuests state) {
        if (def.requiredAlignment().isEmpty() || state.getLockedBranch().isEmpty()) {
            return false;
        }
        KarmaAlignment locked = state.getLockedBranch().get();
        return locked != def.requiredAlignment().get() || locked != state.getAlignment();
    }
}
