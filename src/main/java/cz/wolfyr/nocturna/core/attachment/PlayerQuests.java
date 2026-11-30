package cz.wolfyr.nocturna.core.attachment;

import com.mojang.serialization.Codec;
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

    public static final PlayerQuests DEFAULT = new PlayerQuests(
            0, Set.of(), Map.of(), Optional.empty(), Optional.empty()
    );

    private static final Codec<KarmaAlignment> ALIGNMENT_CODEC = Codec.STRING.xmap(
            str -> KarmaAlignment.valueOf(str.toUpperCase(Locale.ROOT)),
            alignment -> alignment.name().toLowerCase(Locale.ROOT)
    );

    public static final MapCodec<PlayerQuests> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("karma", 0).forGetter(PlayerQuests::getKarma),
            Identifier.CODEC.listOf().xmap(Set::copyOf, ArrayList::new)
                    .optionalFieldOf("completed_quests", Set.of()).forGetter(PlayerQuests::getCompletedQuests),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT)
                    .optionalFieldOf("progress_counters", Map.of()).forGetter(PlayerQuests::getProgressCounters),
            ALIGNMENT_CODEC.optionalFieldOf("locked_branch").forGetter(PlayerQuests::getLockedBranch),
            Identifier.CODEC.optionalFieldOf("active_hidden_passive").forGetter(PlayerQuests::getActiveHiddenPassive)
    ).apply(instance, PlayerQuests::new));

    public static final Codec<PlayerQuests> CODEC = MAP_CODEC.codec();

    public static final StreamCodec<ByteBuf, PlayerQuests> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private final int karma;
    private final Set<Identifier> completedQuests;
    private final Map<Identifier, Integer> progressCounters;
    private final Optional<KarmaAlignment> lockedBranch;
    private final Optional<Identifier> activeHiddenPassive;

    public PlayerQuests(
            int karma,
            Set<Identifier> completedQuests,
            Map<Identifier, Integer> progressCounters,
            Optional<KarmaAlignment> lockedBranch,
            Optional<Identifier> activeHiddenPassive
    ) {
        this.karma = KarmaRules.clampKarma(karma);
        this.completedQuests = Set.copyOf(completedQuests);
        this.progressCounters = Map.copyOf(progressCounters);
        this.lockedBranch = Objects.requireNonNull(lockedBranch, "lockedBranch cannot be null");
        this.activeHiddenPassive = Objects.requireNonNull(activeHiddenPassive, "activeHiddenPassive cannot be null");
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

    public boolean isCompleted(Identifier questId) {
        return completedQuests.contains(questId);
    }

    public int getProgress(Identifier questId) {
        return progressCounters.getOrDefault(questId, 0);
    }

    public PlayerQuests withKarma(int newKarma) {
        return new PlayerQuests(newKarma, completedQuests, progressCounters, lockedBranch, activeHiddenPassive);
    }

    public PlayerQuests withCompletedQuest(Identifier questId) {
        Set<Identifier> nextCompleted = new HashSet<>(completedQuests);
        nextCompleted.add(questId);
        Map<Identifier, Integer> nextCounters = new HashMap<>(progressCounters);
        nextCounters.remove(questId);
        return new PlayerQuests(karma, nextCompleted, nextCounters, lockedBranch, activeHiddenPassive);
    }

    public PlayerQuests withProgress(Identifier questId, int count) {
        Map<Identifier, Integer> nextCounters = new HashMap<>(progressCounters);
        nextCounters.put(questId, Math.max(0, count));
        return new PlayerQuests(karma, completedQuests, nextCounters, lockedBranch, activeHiddenPassive);
    }

    public PlayerQuests withLockedBranch(Optional<KarmaAlignment> branch) {
        return new PlayerQuests(karma, completedQuests, progressCounters, branch, activeHiddenPassive);
    }

    public PlayerQuests withActiveHiddenPassive(Optional<Identifier> passiveId) {
        return new PlayerQuests(karma, completedQuests, progressCounters, lockedBranch, passiveId);
    }
}
