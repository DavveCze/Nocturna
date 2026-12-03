package cz.wolfyr.nocturna.core.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.karma.KarmaRules;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.*;

/**
 * Per-player attachment storing karma, quest progress, locked karma branch,
 * and the active hidden passive skill (at most one).
 */
public final class PlayerQuests {

    public enum TransformationOrigin {
        BITE("bite"),
        ELIXIR("elixir"),
        LEGACY_RECOVERY("legacy_recovery");

        private final String id;

        TransformationOrigin(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Optional<TransformationOrigin> fromId(String raw) {
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            String normalized = raw.toLowerCase(Locale.ROOT);
            for (TransformationOrigin origin : values()) {
                if (origin.id.equals(normalized)) {
                    return Optional.of(origin);
                }
            }
            return Optional.empty();
        }
    }

    public static final PlayerQuests DEFAULT = new PlayerQuests(
            0, Set.of(), Map.of(), Optional.empty(), Optional.empty(), Set.of(), Set.of(), Optional.empty()
    );

    private static final Codec<KarmaAlignment> ALIGNMENT_CODEC = Codec.STRING.comapFlatMap(
            str -> {
                String normalized = str.toLowerCase(Locale.ROOT);
                for (KarmaAlignment alignment : KarmaAlignment.values()) {
                    if (alignment.id().equals(normalized)) {
                        return DataResult.success(alignment);
                    }
                }
                return DataResult.error(() -> "Unknown KarmaAlignment: " + str);
            },
            KarmaAlignment::id
    );

    private static final Codec<TransformationOrigin> ORIGIN_CODEC = Codec.STRING.comapFlatMap(
            str -> TransformationOrigin.fromId(str)
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown TransformationOrigin: " + str)),
            TransformationOrigin::id
    );

    public static final MapCodec<PlayerQuests> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("karma", 0).forGetter(PlayerQuests::getKarma),
            Identifier.CODEC.listOf().xmap(Set::copyOf, ArrayList::new)
                    .optionalFieldOf("completed_quests", Set.of()).forGetter(PlayerQuests::getCompletedQuests),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT)
                    .optionalFieldOf("progress_counters", Map.of()).forGetter(PlayerQuests::getProgressCounters),
            ALIGNMENT_CODEC.optionalFieldOf("locked_branch").forGetter(PlayerQuests::getLockedBranch),
            Identifier.CODEC.optionalFieldOf("active_hidden_passive").forGetter(PlayerQuests::getActiveHiddenPassive),
            Identifier.CODEC.listOf().xmap(Set::copyOf, ArrayList::new)
                    .optionalFieldOf("unlocked_codex_pages", Set.of()).forGetter(PlayerQuests::getUnlockedCodexPages),
            Identifier.CODEC.listOf().xmap(Set::copyOf, ArrayList::new)
                    .optionalFieldOf("bred_livestock_types", Set.of()).forGetter(PlayerQuests::getBredLivestockTypes),
            ORIGIN_CODEC.optionalFieldOf("first_transformation_origin").forGetter(PlayerQuests::getFirstTransformationOrigin)
    ).apply(instance, PlayerQuests::new));

    public static final Codec<PlayerQuests> CODEC = MAP_CODEC.codec();

    public static final StreamCodec<ByteBuf, PlayerQuests> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private final int karma;
    private final Set<Identifier> completedQuests;
    private final Map<Identifier, Integer> progressCounters;
    private final Optional<KarmaAlignment> lockedBranch;
    private final Optional<Identifier> activeHiddenPassive;
    private final Set<Identifier> unlockedCodexPages;
    private final Set<Identifier> bredLivestockTypes;
    private final Optional<TransformationOrigin> firstTransformationOrigin;

    public PlayerQuests(
            int karma,
            Set<Identifier> completedQuests,
            Map<Identifier, Integer> progressCounters,
            Optional<KarmaAlignment> lockedBranch,
            Optional<Identifier> activeHiddenPassive
    ) {
        this(karma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive, Set.of(), Set.of(), Optional.empty());
    }

    public PlayerQuests(
            int karma,
            Set<Identifier> completedQuests,
            Map<Identifier, Integer> progressCounters,
            Optional<KarmaAlignment> lockedBranch,
            Optional<Identifier> activeHiddenPassive,
            Set<Identifier> unlockedCodexPages,
            Set<Identifier> bredLivestockTypes
    ) {
        this(karma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive,
                unlockedCodexPages, bredLivestockTypes, Optional.empty());
    }

    public PlayerQuests(
            int karma,
            Set<Identifier> completedQuests,
            Map<Identifier, Integer> progressCounters,
            Optional<KarmaAlignment> lockedBranch,
            Optional<Identifier> activeHiddenPassive,
            Set<Identifier> unlockedCodexPages,
            Set<Identifier> bredLivestockTypes,
            Optional<TransformationOrigin> firstTransformationOrigin
    ) {
        this.karma = KarmaRules.clampKarma(karma);
        this.completedQuests = Set.copyOf(completedQuests);
        this.progressCounters = Map.copyOf(progressCounters);
        this.lockedBranch = Objects.requireNonNull(lockedBranch, "lockedBranch cannot be null");
        this.activeHiddenPassive = Objects.requireNonNull(activeHiddenPassive, "activeHiddenPassive cannot be null");
        this.unlockedCodexPages = Set.copyOf(unlockedCodexPages);
        this.bredLivestockTypes = Set.copyOf(bredLivestockTypes);
        this.firstTransformationOrigin = Objects.requireNonNull(
                firstTransformationOrigin, "firstTransformationOrigin cannot be null"
        );
    }

    public int getKarma() {
        return karma;
    }

    public KarmaAlignment getAlignment() {
        return KarmaRules.resolveAlignment(karma);
    }

    public Set<Identifier> getCompletedQuests() {
        return completedQuests;
    }

    public Map<Identifier, Integer> getProgressCounters() {
        return progressCounters;
    }

    public Optional<KarmaAlignment> getLockedBranch() {
        return lockedBranch;
    }

    public Optional<Identifier> getActiveHiddenPassive() {
        return activeHiddenPassive;
    }

    public Set<Identifier> getUnlockedCodexPages() {
        return unlockedCodexPages;
    }

    public Set<Identifier> getBredLivestockTypes() {
        return bredLivestockTypes;
    }

    public Optional<TransformationOrigin> getFirstTransformationOrigin() {
        return firstTransformationOrigin;
    }

    public boolean isCompleted(Identifier questId) {
        return completedQuests.contains(questId);
    }

    public int getProgress(Identifier questId) {
        return progressCounters.getOrDefault(questId, 0);
    }

    public PlayerQuests withKarma(int newKarma) {
        return new PlayerQuests(newKarma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive, unlockedCodexPages, bredLivestockTypes, firstTransformationOrigin);
    }

    public PlayerQuests withCompletedQuest(Identifier questId) {
        Set<Identifier> nextCompleted = new HashSet<>(completedQuests);
        nextCompleted.add(questId);
        Map<Identifier, Integer> nextCounters = new HashMap<>(progressCounters);
        nextCounters.remove(questId);
        return new PlayerQuests(karma, nextCompleted, nextCounters, lockedBranch, activeHiddenPassive, unlockedCodexPages, bredLivestockTypes, firstTransformationOrigin);
    }

    public PlayerQuests withProgress(Identifier questId, int count) {
        Map<Identifier, Integer> nextCounters = new HashMap<>(progressCounters);
        nextCounters.put(questId, Math.max(0, count));
        return new PlayerQuests(karma, completedQuests, nextCounters, lockedBranch, activeHiddenPassive, unlockedCodexPages, bredLivestockTypes, firstTransformationOrigin);
    }

    public PlayerQuests withLockedBranch(Optional<KarmaAlignment> branch) {
        return new PlayerQuests(karma, completedQuests, progressCounters, branch, activeHiddenPassive, unlockedCodexPages, bredLivestockTypes, firstTransformationOrigin);
    }

    public PlayerQuests withActiveHiddenPassive(Optional<Identifier> passiveId) {
        return new PlayerQuests(karma, completedQuests, progressCounters, lockedBranch, passiveId, unlockedCodexPages, bredLivestockTypes, firstTransformationOrigin);
    }

    public PlayerQuests withUnlockedCodexPages(Collection<Identifier> pageIds) {
        if (pageIds.isEmpty()) {
            return this;
        }
        Set<Identifier> nextPages = new HashSet<>(unlockedCodexPages);
        if (!nextPages.addAll(pageIds)) {
            return this;
        }
        return new PlayerQuests(karma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive, nextPages, bredLivestockTypes, firstTransformationOrigin);
    }

    public PlayerQuests withBredLivestockType(Identifier entityTypeId) {
        if (bredLivestockTypes.contains(entityTypeId)) {
            return this;
        }
        Set<Identifier> nextTypes = new HashSet<>(bredLivestockTypes);
        nextTypes.add(entityTypeId);
        return new PlayerQuests(karma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive, unlockedCodexPages, nextTypes, firstTransformationOrigin);
    }

    public PlayerQuests withFirstTransformationOrigin(Optional<TransformationOrigin> origin) {
        Objects.requireNonNull(origin, "origin cannot be null");
        if (firstTransformationOrigin.equals(origin)) {
            return this;
        }
        return new PlayerQuests(karma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive, unlockedCodexPages, bredLivestockTypes, origin);
    }
}
