# 007 — Manual Test: Silver, Weaponry & Werewolf Silver Weakness

## Prerequisites
- Minecraft 26.1.2 + NeoForge 26.1.2.130 client/server running.
- Two players (or one player + `/nocturna` commands to toggle werewolf archetype).

## Test Cases

### 1. Creative Tab & Textures
- Open the Nocturna creative tab.
- Verify `silver_ore`, `deepslate_silver_ore`, `silver_block`, `raw_silver`, `silver_ingot`, `silver_nugget`, `silver_sword`, `silver_dagger` are all present with 16x16 textures and localized names (EN & CS).

### 2. Mining, Loot Tables & Recipes
- Mine `silver_ore` and `deepslate_silver_ore` with a stone+ pickaxe -> drops `raw_silver` (more with Fortune, ore block with Silk Touch).
- Smelt/blast `raw_silver`, `silver_ore`, `deepslate_silver_ore` -> produces `silver_ingot`.
- Craft `silver_block` <-> 9 `silver_ingot` <-> 9 `silver_nugget`.
- Craft `silver_sword` (2 ingots + 1 stick) and `silver_dagger` (1 ingot + 1 stick).

### 3. Overworld Worldgen
- Create a new Overworld and inspect underground between Y -64 and Y 48 (e.g. spectator mode).
- Verify `nocturna:silver_ore` generates in stone and `nocturna:deepslate_silver_ore` generates in deepslate.

### 4. Silver Dagger Bleeding
- Hit any living entity with `silver_dagger`.
- Verify `nocturna:bleeding` effect is applied (and deepens on subsequent hits).

### 5. Werewolf Silver Weakness
- Hit a werewolf player with `silver_sword` or `silver_dagger`.
- Verify incoming damage is multiplied by `2.5x` compared to a human player.
