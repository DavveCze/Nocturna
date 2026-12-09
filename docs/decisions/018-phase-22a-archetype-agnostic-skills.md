# 018 — Phase 22A: Archetype-Agnostic Skill System Foundation

## Summary

Phase 22A decouples the core skill system from `WerewolfSkills` and hardcoded `ARCHETYPE_WEREWOLF` checks in preparation for adding Hunter as a second playable archetype.

## Skill System Architecture

- **Reusable Data Model** (unchanged): `AbilityDefinition`, `AbilityBranch`, `AbilityType`, `ParentRequirement` remain archetype-agnostic.
- **`ArchetypeSkillTree`**: Immutable per-archetype skill tree definition holding:
  - `skills` (`Map<Identifier, AbilityDefinition>`)
  - `innateCoreSkills` (`List<Identifier>`)
  - `cyclableActiveAbilities` (`List<Identifier>`)
  - `mutuallyExclusiveGroupSets` (`Set<Set<String>>`)
  - `activeAbilityHandlers` (`Map<Identifier, Consumer<ServerPlayer>>`)
  - `passiveModifierHandler`, `clearModifiersHandler`, `passiveTickHandler`
- **`SkillRegistry`**: Central `ConcurrentHashMap`-backed registry keyed by archetype `Identifier` (plus a skill-ID index). `WerewolfSkills.register()` registers `NocturnaConstants.ARCHETYPE_WEREWOLF` (also initialized statically by `SkillRegistry` for headless JUnit tests).
- **`AbilitySelectionRules`**: Pure, archetype-agnostic active ability selection/cycling rules; `WerewolfAbilityRules` delegates to it for backwards compatibility.
- **`SkillService`**:
  - `UnlockResult` and `ActivationResult` use `NO_ARCHETYPE` instead of `NOT_WEREWOLF`.
  - `validateUnlock`, `unlockAbility`, `isAbilityExcluded`, `validateActivation`, `activateAbility`, `activateSelectedAbility`, and `cycleSelectedActiveAbility` look up the player's `ArchetypeSkillTree` from `SkillRegistry`.
  - `applyPassiveModifiers` applies the active archetype's passive modifiers and clears inactive archetypes' modifiers.
  - `tickPassiveEffects` delegates to the active archetype's `passiveTickHandler`.
  - All existing Werewolf skill IDs, modifiers, and calculation helpers (`calculatePassiveBonuses`, `calculatePassiveRegenAmount`, etc.) are preserved unchanged.

## Audit of Other Layers for Second Playable Archetype (Hunter)

### 1. Progression Layer
- **Already generic**: `PlayerProgression` stores `level`, `experience`, `skillPoints`, `unlockedAbilities`, `cooldowns`, `selectedActiveAbility`, and `moralPath` using `Identifier`s. `ProgressionMath` is archetype-agnostic. `NocturnaConstants.ARCHETYPE_HUNTER` (`nocturna:hunter`) is now defined alongside `ARCHETYPE_WEREWOLF`.
- **Werewolf-specific assumptions**:
  - `PlayerProgression` carries Werewolf-only fields (`activePendantId`, `pendantCharges`, `suppressedFullMoonDay`, `firstFullMoonTrialDay`), which safely default to empty/`0`/`-1` for non-werewolf archetypes.
  - `CommonPlayerEvents.onLivingDeath` (lines 670–693) grants monster-kill XP only when `trans.isArchetype(ARCHETYPE_WEREWOLF) && !trans.isHuman()`. Hunter will need its own XP-granting event/quest hooks (e.g. `HunterQuestEvents` / `CommonPlayerEvents` or an archetype XP rule).

### 2. Quest & Codex Layer
- **Already generic**: `QuestService` (`registerArchetypeQuests`, `getQuestsForArchetype`) and `CodexPageRegistry` (`registerArchetypePages`, `getPagesForArchetype`) are already keyed by `archetypeId`. `SwitchKarmaBranchPayload` and `SelectHiddenPassivePayload` are generic.
- **Werewolf-specific assumptions**:
  - `QuestService.adjustKarma` falls back to `ARCHETYPE_WEREWOLF` when `trans.getArchetypeId()` is empty; for Hunter players `trans.getArchetypeId()` will return `ARCHETYPE_HUNTER` so Hunter codex pages will be used automatically once registered.
  - `QuestService.evaluateWerewolfMilestones` and `migrateLegacyWerewolfState` are explicitly gated to `ARCHETYPE_WEREWOLF` and will not affect Hunter.

### 3. Network Layer
- **Already generic**: `UnlockAbilityPayload`, `ActivateAbilityPayload`, `CycleActiveAbilityPayload`, `SwitchKarmaBranchPayload`, and `SelectHiddenPassivePayload` delegate to `SkillService` / `QuestService` with no Werewolf-only checks.
- **Werewolf-specific payloads**: `ToggleFormPayload`, `HowlAnimationPayload`, `SaveWerewolfAppearancePayload`, `SaveWerewolfAppearanceResultPayload` are intentionally Werewolf-specific.

### 4. GUI & Client Layer
- **Generalized in 22A**:
  - `SkillTreeScreen` now accepts `archetypeId`, looks up nodes and parent names via `SkillRegistry`, checks exclusions via `SkillService.isAbilityExcluded(archetypeId, ...)`, preserves the custom Werewolf layout for `ARCHETYPE_WEREWOLF`, and provides a generic grid layout driven by `AbilityDefinition.branch()`, `column()`, and `row()` for any other archetype.
  - `ClientForgeEvents` (`OPEN_SKILL_TREE` keybind) now checks `SkillRegistry.isRegistered(archetypeId)` instead of `isArchetype(ARCHETYPE_WEREWOLF)`, showing `message.nocturna.no_archetype` if the player has no skill-tree archetype.
- **Werewolf-specific UI**:
  - `CodexScreen` hides the Werewolf Appearance button for non-werewolves (`isWerewolfPlayer()`), and falls back to `ARCHETYPE_WEREWOLF` codex pages only when `trans.getArchetypeId()` is empty.
  - `ClientForgeEvents` form-toggle keys (`TOGGLE_FORM`, `TOGGLE_DIRE_FORM`) and `OPEN_APPEARANCE_EDITOR` remain Werewolf-specific.
