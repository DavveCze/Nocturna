# Manual Test 014 — Unlockable Codex Pages

1. **Initial State**:
   - Open `Codex Lycanis` as a new player.
   - Verify two tabs are visible at the top: **Story & Quests** and **Codex Entries**.
   - Switch to **Codex Entries** and verify only 1 page (`The Lycanthrope's Curse` / `Vlkodlačí kletba`) is unlocked (`Page 1 / 1`).
2. **Quest Unlock & Notification**:
   - Complete `next_fullmoon` (e.g., via gameplay or `/nocturna quest complete next_fullmoon`).
   - Verify chat displays `New page unlocked in Codex Lycanis: Full Moon & Forms!` (or Czech equivalent).
   - Open `Codex Lycanis` -> **Codex Entries** and verify `Page 1 / 2` with `<` / `>` navigation working cleanly and text wrapping within the panel.
3. **Story & Quests Tab**:
   - Switch back to **Story & Quests** and verify Karma, quest list, and dynamic branch/passive buttons still render and function normally.
