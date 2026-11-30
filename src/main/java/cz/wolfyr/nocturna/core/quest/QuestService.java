package cz.wolfyr.nocturna.core.quest;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.codex.CodexPageDefinition;
import cz.wolfyr.nocturna.core.codex.CodexPageRegistry;
import cz.wolfyr.nocturna.core.codex.CodexPageRules;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.karma.KarmaRules;
import cz.wolfyr.nocturna.core.skill.SkillService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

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

    private static final Map<Identifier, List<QuestDefinition>> ARCHETYPE_QUESTS = new ConcurrentHashMap<>();
    private static final Map<Identifier, QuestDefinition> QUESTS_BY_ID = new ConcurrentHashMap<>();

    private QuestService() {}

    public static void registerArchetypeQuests(Identifier archetypeId, List<QuestDefinition> quests) {
        ARCHETYPE_QUESTS.put(archetypeId, List.copyOf(quests));
        for (QuestDefinition def : quests) {
            QUESTS_BY_ID.put(def.id(), def);
        }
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
            player.setData(ModAttachments.QUESTS, current.withKarma(nextKarma));
            player.syncData(ModAttachments.QUESTS);
        }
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
        if (state.isCompleted(questId)) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.getArchetypeId().equals(def.archetypeId())) {
            return false;
        }
        if (!QuestVisibilityRules.arePrerequisitesMet(def, state.getCompletedQuests())) {
            return false;
        }
        if (isSuspended(def, state)) {
            return false;
        }
        if (def.requiredAlignment().isPresent() && state.getLockedBranch().isEmpty()) {
            if (def.requiredAlignment().get() != state.getAlignment()) {
                return false;
            }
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

    public static boolean completeQuest(ServerPlayer player, Identifier questId) {
        Optional<QuestDefinition> defOpt = getQuest(questId);
        if (defOpt.isEmpty()) {
            return false;
        }
        QuestDefinition def = defOpt.get();
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        if (state.isCompleted(questId)) {
            return false;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.getArchetypeId().equals(def.archetypeId())) {
            return false;
        }
        if (!QuestVisibilityRules.arePrerequisitesMet(def, state.getCompletedQuests())) {
            return false;
        }
        if (isSuspended(def, state)) {
            return false;
        }
        if (def.requiredAlignment().isPresent()) {
            if (state.getLockedBranch().isEmpty()) {
                if (def.requiredAlignment().get() != state.getAlignment()) {
                    return false;
                }
                state = state.withLockedBranch(Optional.of(def.requiredAlignment().get()));
            }
        }

        PlayerQuests updatedQuests = state.withCompletedQuest(questId);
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

        List<CodexPageDefinition> newlyUnlocked = CodexPageRules.getNewlyUnlockedPages(
                CodexPageRegistry.getPagesForArchetype(def.archetypeId()),
                state.getCompletedQuests(),
                updatedQuests.getCompletedQuests(),
                updatedQuests.getAlignment()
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

    public static void switchKarmaBranch(ServerPlayer player) {
        PlayerQuests state = player.getData(ModAttachments.QUESTS);
        KarmaAlignment current = state.getAlignment();
        if (state.getLockedBranch().isPresent() && state.getLockedBranch().get() != current) {
            player.setData(ModAttachments.QUESTS, state.withLockedBranch(Optional.of(current)));
            player.syncData(ModAttachments.QUESTS);
            player.sendSystemMessage(
                    Component.translatable("message.nocturna.quest.branch_switched",
                            Component.translatable("karma.nocturna.alignment." + current.id())),
                    false
            );
        }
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

    private static boolean isSuspended(QuestDefinition def, PlayerQuests state) {
        return def.requiredAlignment().isPresent()
                && state.getLockedBranch().isPresent()
                && state.getLockedBranch().get() != state.getAlignment();
    }
}
