# 014 — Unlockable Codex Pages

## Context
`CodexScreen` previously had static placeholder pages alongside the dynamic Questline tab. To support rich, spoiler-free lore and gameplay guidance for Werewolves (and future Vampires & Hunters), we need a shared, data-driven unlockable page system.

## Decision
1. **Shared Core Model (`cz.wolfyr.nocturna.core.codex`)**:
   - `CodexPageDefinition`: Immutable record (`id`, `archetypeId`, `titleKey`, `bodyKey`, `requiredAnyQuest`, `requiredAlignment`).
   - `CodexPageRules`: Pure, deterministic filtering (`getUnlockedPages`, `getNewlyUnlockedPages`, `isUnlocked`) that omits locked pages to prevent spoilers.
   - `CodexPageRegistry`: Archetype-keyed registry keeping `core` decoupled from `werewolves`.
2. **Werewolf Entries (`cz.wolfyr.nocturna.werewolves.codex.WerewolfCodexPages`)**:
   - `intro_curse` (always unlocked)
   - `fullmoon_and_forms` (after `next_fullmoon`)
   - `lost_village_page` (after `find_village_werewolf`)
   - `karma_balance` (after `sature_your_hunger`)
   - `hidden_passives` (after `there_is_no_safe_place` or `harbinger_of_the_death`)
   - `silver_and_hunters` (after `there_is_no_safe_place`, `ive_gained_more_power`, or `harbinger_of_the_death`)
3. **UI & Notifications**:
   - `CodexScreen` now has two top tabs: **Story & Quests** and **Codex Entries** (with `<` / `>` pagination, `Page X / Y` indicator, and `Font.split` text wrapping).
   - `QuestService.completeQuest` checks `CodexPageRules.getNewlyUnlockedPages` and sends a system chat notification when a new page unlocks.
