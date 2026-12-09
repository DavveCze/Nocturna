package cz.wolfyr.nocturna.core.skill;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Immutable definition of an archetype's skill tree, including its abilities,
 * mutually exclusive branch groups, cyclable active abilities, and server-side
 * execution hooks.
 */
public final class ArchetypeSkillTree {

    private final Identifier archetypeId;
    private final Map<Identifier, AbilityDefinition> skills;
    private final List<Identifier> innateCoreSkills;
    private final List<Identifier> cyclableActiveAbilities;
    private final Set<Set<String>> mutuallyExclusiveGroupSets;
    private final Map<Identifier, Consumer<ServerPlayer>> activeAbilityHandlers;
    private final Consumer<ServerPlayer> passiveModifierHandler;
    private final Consumer<ServerPlayer> clearModifiersHandler;
    private final Consumer<ServerPlayer> passiveTickHandler;

    private ArchetypeSkillTree(Builder builder) {
        this.archetypeId = Objects.requireNonNull(builder.archetypeId, "archetypeId cannot be null");
        this.skills = Collections.unmodifiableMap(new LinkedHashMap<>(builder.skills));
        this.innateCoreSkills = List.copyOf(builder.innateCoreSkills);
        this.cyclableActiveAbilities = List.copyOf(builder.cyclableActiveAbilities);
        this.mutuallyExclusiveGroupSets = builder.mutuallyExclusiveGroupSets.stream()
                .map(Set::copyOf)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        this.activeAbilityHandlers = Map.copyOf(builder.activeAbilityHandlers);
        this.passiveModifierHandler = builder.passiveModifierHandler;
        this.clearModifiersHandler = builder.clearModifiersHandler;
        this.passiveTickHandler = builder.passiveTickHandler;
    }

    public Identifier getArchetypeId() {
        return archetypeId;
    }

    public Optional<AbilityDefinition> getSkill(Identifier abilityId) {
        return Optional.ofNullable(skills.get(abilityId));
    }

    public Collection<AbilityDefinition> getAllSkills() {
        return skills.values();
    }

    public List<AbilityDefinition> getByBranch(AbilityBranch branch) {
        return skills.values().stream()
                .filter(a -> a.branch() == branch)
                .toList();
    }

    public List<Identifier> getInnateCoreSkills() {
        return innateCoreSkills;
    }

    public List<Identifier> getCyclableActiveAbilities() {
        return cyclableActiveAbilities;
    }

    public Set<Set<String>> getMutuallyExclusiveGroupSets() {
        return mutuallyExclusiveGroupSets;
    }

    public boolean areGroupsConflicting(String group1, String group2) {
        if (group1 == null || group2 == null || group1.equals(group2)) {
            return false;
        }
        for (Set<String> conflictSet : mutuallyExclusiveGroupSets) {
            if (conflictSet.contains(group1) && conflictSet.contains(group2)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasActiveHandler(Identifier abilityId) {
        return activeAbilityHandlers.containsKey(abilityId);
    }

    public boolean activateAbility(ServerPlayer player, Identifier abilityId) {
        Consumer<ServerPlayer> handler = activeAbilityHandlers.get(abilityId);
        if (handler == null) {
            return false;
        }
        handler.accept(player);
        return true;
    }

    public void applyPassiveModifiers(ServerPlayer player) {
        if (passiveModifierHandler != null) {
            passiveModifierHandler.accept(player);
        }
    }

    public void clearPassiveModifiers(ServerPlayer player) {
        if (clearModifiersHandler != null) {
            clearModifiersHandler.accept(player);
        }
    }

    public void tickPassiveEffects(ServerPlayer player) {
        if (passiveTickHandler != null) {
            passiveTickHandler.accept(player);
        }
    }

    public static Builder builder(Identifier archetypeId) {
        return new Builder(archetypeId);
    }

    public static final class Builder {
        private final Identifier archetypeId;
        private final Map<Identifier, AbilityDefinition> skills = new LinkedHashMap<>();
        private List<Identifier> innateCoreSkills = List.of();
        private List<Identifier> cyclableActiveAbilities = List.of();
        private Set<Set<String>> mutuallyExclusiveGroupSets = Set.of();
        private final Map<Identifier, Consumer<ServerPlayer>> activeAbilityHandlers = new LinkedHashMap<>();
        private Consumer<ServerPlayer> passiveModifierHandler;
        private Consumer<ServerPlayer> clearModifiersHandler;
        private Consumer<ServerPlayer> passiveTickHandler;

        private Builder(Identifier archetypeId) {
            this.archetypeId = Objects.requireNonNull(archetypeId, "archetypeId cannot be null");
        }

        public Builder addSkill(AbilityDefinition def) {
            Objects.requireNonNull(def, "def cannot be null");
            if (skills.put(def.id(), def) != null) {
                throw new IllegalArgumentException("Duplicate ability ID in " + archetypeId + ": " + def.id());
            }
            return this;
        }

        public Builder addSkills(Collection<AbilityDefinition> defs) {
            for (AbilityDefinition def : defs) {
                addSkill(def);
            }
            return this;
        }

        public Builder innateCoreSkills(List<Identifier> innateCoreSkills) {
            this.innateCoreSkills = List.copyOf(innateCoreSkills);
            return this;
        }

        public Builder cyclableActiveAbilities(List<Identifier> cyclableActiveAbilities) {
            this.cyclableActiveAbilities = List.copyOf(cyclableActiveAbilities);
            return this;
        }

        public Builder mutuallyExclusiveGroupSets(Set<Set<String>> mutuallyExclusiveGroupSets) {
            this.mutuallyExclusiveGroupSets = mutuallyExclusiveGroupSets;
            return this;
        }

        public Builder activeHandler(Identifier abilityId, Consumer<ServerPlayer> handler) {
            Objects.requireNonNull(abilityId, "abilityId cannot be null");
            Objects.requireNonNull(handler, "handler cannot be null");
            this.activeAbilityHandlers.put(abilityId, handler);
            return this;
        }

        public Builder passiveModifierHandler(Consumer<ServerPlayer> handler) {
            this.passiveModifierHandler = handler;
            return this;
        }

        public Builder clearModifiersHandler(Consumer<ServerPlayer> handler) {
            this.clearModifiersHandler = handler;
            return this;
        }

        public Builder passiveTickHandler(Consumer<ServerPlayer> handler) {
            this.passiveTickHandler = handler;
            return this;
        }

        public ArchetypeSkillTree build() {
            return new ArchetypeSkillTree(this);
        }
    }
}
