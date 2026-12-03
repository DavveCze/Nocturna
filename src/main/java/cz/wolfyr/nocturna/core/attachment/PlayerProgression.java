package cz.wolfyr.nocturna.core.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import cz.wolfyr.nocturna.core.progression.ProgressionMath;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.*;

/**
 * Private player progression attachment holding levels, XP, skill points, and unlocked abilities.
 * Synchronized only to the owner player.
 */
public final class PlayerProgression {
    public static final Identifier ARCHETYPE_HUNTER = Identifier.fromNamespaceAndPath("nocturna", "hunter");
    public static final int MAX_PENDANT_CHARGES = 1;
    public static final PlayerProgression DEFAULT = new PlayerProgression(1, 0, 0, Set.of(), Map.of(), Optional.empty(), Optional.empty(), 0, -1L, -1L, Optional.empty());

    public static final MapCodec<PlayerProgression> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerProgression::getLevel),
            Codec.INT.optionalFieldOf("experience", 0).forGetter(PlayerProgression::getExperience),
            Codec.INT.optionalFieldOf("skill_points", 0).forGetter(PlayerProgression::getSkillPoints),
            Identifier.CODEC.listOf().xmap(Set::copyOf, ArrayList::new).optionalFieldOf("unlocked_abilities", Set.of()).forGetter(PlayerProgression::getUnlockedAbilities),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT).optionalFieldOf("cooldowns", Map.of()).forGetter(PlayerProgression::getCooldowns),
            Identifier.CODEC.optionalFieldOf("moral_path").forGetter(PlayerProgression::getMoralPath),
            UUIDUtil.CODEC.optionalFieldOf("active_pendant_id").forGetter(PlayerProgression::getActivePendantId),
            Codec.INT.optionalFieldOf("pendant_charges", 0).forGetter(PlayerProgression::getPendantCharges),
            Codec.LONG.optionalFieldOf("suppressed_full_moon_day", -1L).forGetter(PlayerProgression::getSuppressedFullMoonDay),
            Codec.LONG.optionalFieldOf("first_full_moon_trial_day", -1L).forGetter(PlayerProgression::getFirstFullMoonTrialDay),
            Identifier.CODEC.optionalFieldOf("selected_active_ability").forGetter(PlayerProgression::getSelectedActiveAbility)
    ).apply(instance, PlayerProgression::new));

    public static final Codec<PlayerProgression> CODEC = MAP_CODEC.codec();

    public static final StreamCodec<ByteBuf, PlayerProgression> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private final int level;
    private final int experience;
    private final int skillPoints;
    private final Set<Identifier> unlockedAbilities;
    private final Map<Identifier, Integer> cooldowns;
    private final Optional<Identifier> moralPath;
    private final Optional<UUID> activePendantId;
    private final int pendantCharges;
    private final long suppressedFullMoonDay;
    private final long firstFullMoonTrialDay;
    private final Optional<Identifier> selectedActiveAbility;

    public PlayerProgression(int level, int experience, int skillPoints,
                             Set<Identifier> unlockedAbilities,
                             Map<Identifier, Integer> cooldowns,
                             Optional<Identifier> moralPath) {
        this(level, experience, skillPoints, unlockedAbilities, cooldowns, moralPath, Optional.empty(), 0, -1L, -1L, Optional.empty());
    }

    public PlayerProgression(int level, int experience, int skillPoints,
                             Set<Identifier> unlockedAbilities,
                             Map<Identifier, Integer> cooldowns,
                             Optional<Identifier> moralPath,
                             Optional<UUID> activePendantId,
                             int pendantCharges,
                             long suppressedFullMoonDay) {
        this(level, experience, skillPoints, unlockedAbilities, cooldowns, moralPath, activePendantId, pendantCharges, suppressedFullMoonDay, -1L, Optional.empty());
    }

    public PlayerProgression(int level, int experience, int skillPoints,
                             Set<Identifier> unlockedAbilities,
                             Map<Identifier, Integer> cooldowns,
                             Optional<Identifier> moralPath,
                             Optional<UUID> activePendantId,
                             int pendantCharges,
                             long suppressedFullMoonDay,
                             long firstFullMoonTrialDay) {
        this(level, experience, skillPoints, unlockedAbilities, cooldowns, moralPath, activePendantId, pendantCharges, suppressedFullMoonDay, firstFullMoonTrialDay, Optional.empty());
    }

    public PlayerProgression(int level, int experience, int skillPoints,
                             Set<Identifier> unlockedAbilities,
                             Map<Identifier, Integer> cooldowns,
                             Optional<Identifier> moralPath,
                             Optional<UUID> activePendantId,
                             int pendantCharges,
                             long suppressedFullMoonDay,
                             long firstFullMoonTrialDay,
                             Optional<Identifier> selectedActiveAbility) {
        this.level = Math.max(1, Math.min(level, ProgressionMath.LEVEL_CAP));
        this.experience = Math.max(0, experience);
        this.skillPoints = Math.max(0, skillPoints);
        this.unlockedAbilities = Set.copyOf(unlockedAbilities);
        this.cooldowns = Map.copyOf(cooldowns);
        this.moralPath = Objects.requireNonNull(moralPath, "moralPath cannot be null");
        this.activePendantId = Objects.requireNonNull(activePendantId, "activePendantId cannot be null");
        this.pendantCharges = Math.max(0, Math.min(pendantCharges, MAX_PENDANT_CHARGES));
        this.suppressedFullMoonDay = suppressedFullMoonDay;
        this.firstFullMoonTrialDay = firstFullMoonTrialDay;
        this.selectedActiveAbility = Objects.requireNonNull(selectedActiveAbility, "selectedActiveAbility cannot be null");
    }

    public int getLevel() {
        return level;
    }

    public int getExperience() {
        return experience;
    }

    public int getSkillPoints() {
        return skillPoints;
    }

    public Set<Identifier> getUnlockedAbilities() {
        return unlockedAbilities;
    }

    public Map<Identifier, Integer> getCooldowns() {
        return cooldowns;
    }

    public Optional<Identifier> getMoralPath() {
        return moralPath;
    }

    public Optional<UUID> getActivePendantId() {
        return activePendantId;
    }

    public int getPendantCharges() {
        return pendantCharges;
    }

    public long getSuppressedFullMoonDay() {
        return suppressedFullMoonDay;
    }

    public long getFirstFullMoonTrialDay() {
        return firstFullMoonTrialDay;
    }

    public Optional<Identifier> getSelectedActiveAbility() {
        return selectedActiveAbility;
    }

    public boolean hasAbility(Identifier abilityId) {
        return unlockedAbilities.contains(abilityId);
    }

    public int getCooldown(Identifier abilityId) {
        return cooldowns.getOrDefault(abilityId, 0);
    }

    public boolean isCooldownReady(Identifier abilityId) {
        return getCooldown(abilityId) <= 0;
    }

    public boolean hasAnyCooldown() {
        return !cooldowns.isEmpty();
    }

    public PlayerProgression setCooldown(Identifier abilityId, int ticks) {
        Map<Identifier, Integer> updated = new HashMap<>(this.cooldowns);
        if (ticks <= 0) {
            updated.remove(abilityId);
        } else {
            updated.put(abilityId, ticks);
        }
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, updated, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay,
                this.firstFullMoonTrialDay, this.selectedActiveAbility);
    }

    /**
     * Decrements all active cooldowns by 1 tick, automatically removing any that reach zero.
     */
    public PlayerProgression tickCooldowns() {
        if (this.cooldowns.isEmpty()) {
            return this;
        }
        Map<Identifier, Integer> updated = new HashMap<>();
        for (Map.Entry<Identifier, Integer> entry : this.cooldowns.entrySet()) {
            int remaining = entry.getValue() - 1;
            if (remaining > 0) {
                updated.put(entry.getKey(), remaining);
            }
        }
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, updated, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay,
                this.firstFullMoonTrialDay, this.selectedActiveAbility);
    }

    /**
     * Adds experience, recalculates level and awards earned skill points.
     */
    public PlayerProgression addExperience(int xpToAdd) {
        if (xpToAdd <= 0) {
            return this;
        }
        int newTotalXp = this.experience + xpToAdd;
        int newLevel = ProgressionMath.getLevelForTotalXp(newTotalXp);
        int earnedPoints = ProgressionMath.calculateEarnedSkillPoints(this.level, newLevel);
        return new PlayerProgression(newLevel, newTotalXp, this.skillPoints + earnedPoints,
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay);
    }

    public PlayerProgression withSkillPoints(int points) {
        return new PlayerProgression(this.level, this.experience, Math.max(0, points),
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay);
    }

    public PlayerProgression addSkillPoints(int points) {
        return withSkillPoints(this.skillPoints + points);
    }

    public PlayerProgression unlockAbility(Identifier abilityId) {
        if (unlockedAbilities.contains(abilityId)) {
            return this;
        }
        Set<Identifier> updated = new HashSet<>(this.unlockedAbilities);
        updated.add(abilityId);
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                updated, this.cooldowns, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay);
    }

    public PlayerProgression withMoralPath(Identifier path) {
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, this.cooldowns, Optional.ofNullable(path),
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay);
    }

    public PlayerProgression withActivePendantId(UUID pendantId) {
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                Optional.ofNullable(pendantId), this.pendantCharges, this.suppressedFullMoonDay);
    }

    public PlayerProgression withPendantCharges(int charges) {
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                this.activePendantId, charges, this.suppressedFullMoonDay);
    }

    public PlayerProgression withSuppressedFullMoonDay(long day) {
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                this.activePendantId, this.pendantCharges, day, this.firstFullMoonTrialDay);
    }

    public PlayerProgression withFirstFullMoonTrialDay(long day) {
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay, day, this.selectedActiveAbility);
    }

    public PlayerProgression withSelectedActiveAbility(Optional<Identifier> abilityId) {
        return new PlayerProgression(this.level, this.experience, this.skillPoints,
                this.unlockedAbilities, this.cooldowns, this.moralPath,
                this.activePendantId, this.pendantCharges, this.suppressedFullMoonDay, this.firstFullMoonTrialDay,
                Objects.requireNonNull(abilityId, "abilityId cannot be null"));
    }

    public PlayerProgression reset() {
        return DEFAULT;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PlayerProgression that = (PlayerProgression) o;
        return level == that.level && experience == that.experience && skillPoints == that.skillPoints
                && unlockedAbilities.equals(that.unlockedAbilities) && cooldowns.equals(that.cooldowns)
                && moralPath.equals(that.moralPath) && selectedActiveAbility.equals(that.selectedActiveAbility);
    }

    @Override
    public int hashCode() {
        return Objects.hash(level, experience, skillPoints, unlockedAbilities, cooldowns, moralPath, selectedActiveAbility);
    }

    @Override
    public String toString() {
        return "PlayerProgression{" +
                "level=" + level +
                ", experience=" + experience +
                ", skillPoints=" + skillPoints +
                ", unlocked=" + unlockedAbilities.size() +
                '}';
    }
}
