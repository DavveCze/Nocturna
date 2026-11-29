# 006 — Silver, Silver Weaponry & Werewolf Silver Weakness

## Status
Accepted

## Context
Werewolves in Nocturna need a dedicated counterplay material: **Silver**.
In the legacy `Supernaturals` / `snweaponry` design, silver is mined in the Overworld, smelted into ingots, crafted into weapons (`silver_sword`, `silver_dagger`), and inflicts severe damage on werewolves. Additionally, `silver_dagger` synergizes with the existing `nocturna:bleeding` effect.

## Decisions

### 1. Silver Blocks & Items
- **Blocks** (`ModBlocks`):
  - `nocturna:silver_ore` (stone ore, requires stone+ pickaxe, drops `raw_silver` with Fortune/Silk Touch)
  - `nocturna:deepslate_silver_ore` (deepslate ore, requires stone+ pickaxe, drops `raw_silver` with Fortune/Silk Touch)
  - `nocturna:silver_block` (storage block, requires iron+ pickaxe, drops itself)
- **Items** (`ModItems`):
  - `nocturna:raw_silver` (smelts/blasts into `silver_ingot`)
  - `nocturna:silver_ingot` (crafted from 9 nuggets or 1 `silver_block`, smelted/blasted from `raw_silver` or ores)
  - `nocturna:silver_nugget` (9 nuggets from 1 `silver_ingot`)
- **Creative Tab**: All blocks and items are added to `ModCreativeTabs.NOCTURNA_TAB`.

### 2. Overworld Worldgen
- Configured & placed features for `nocturna:silver_ore` (lower/mid Overworld, e.g., Y -32 to 48) and `nocturna:deepslate_silver_ore` (deep Overworld, Y -64 to 0) using `minecraft:ore` and `neoforge:add_features` biome modifier targeting `#minecraft:is_overworld` at `underground_ores`.

### 3. Silver Weapons & Tag
- **ToolMaterial**: `SILVER` — durability `220`, speed `7.0F`, attackDamageBonus `2.0F`, enchantmentValue `20`, repairable with `#nocturna:silver_repair_materials` (or `silver_ingot` tag).
- **`nocturna:silver_sword`**: Balanced sword (`attackDamageBaseline = 3.0F`, `attackSpeed = -2.4F` -> 6.0 total damage, 1.6 attack speed).
- **`nocturna:silver_dagger`** (`SilverDaggerItem`): Faster attack, lower base damage (`attackDamageBaseline = 1.0F`, `attackSpeed = -1.8F` -> 4.0 total damage, 2.2 attack speed). On `hurtEnemy`, server-side applies or deepens existing `nocturna:bleeding` via `CombatEventHandler.applyOrDeepenBleeding(target)`.
- **Item Tag**: `nocturna:silver_weapons` containing `nocturna:silver_sword` and `nocturna:silver_dagger`.

### 4. Werewolf Silver Weakness (Server-Authoritative)
- `SilverCombatRules.applySilverWeakness(float incomingDamage, boolean targetIsWerewolf, boolean weaponIsSilver)` multiplies incoming damage by `NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER` (`2.5F`) when `targetIsWerewolf && weaponIsSilver && incomingDamage > 0.0F`.
- Hooked into `CommonPlayerEvents` via `LivingIncomingDamageEvent` (server-side only).


## Aktualizace: Refaktor `DaggerItem`, dual-wielding a házení (`ThrownDaggerEntity`)
- `SilverDaggerItem` byl zobecněn na znovupoužitelnou základní třídu `cz.wolfyr.nocturna.core.item.DaggerItem` (připravenou pro budoucí dýky z dalších materiálů).
- `DaggerCombatRules` odděluje čistou logiku rozhodování bez kolize ovládání:
  - Krátký pravý klik (`< 8` ticků) s dýkou v `OFF_HAND` a dýkou nebo prázdnou rukou v `MAIN_HAND` provede rychlý offhand sek (dosah ~3.0 bloky, animace `OFF_HAND`, cooldown `offhandCooldownTicks`, silver násobič `2.5x`, `Bleeding`, -1 durability).
  - Podržení pravého kliku (`>= 8` ticků) a puštění hodí `ThrownDaggerEntity` nesoucí přesný `ItemStack` (durability, enchanty).
- `ThrownDaggerEntity` (`nocturna:thrown_dagger`) při zásahu živé entity udělí `thrownDamage` (s `2.5x` silver násobičem proti vlkodlakům), aplikuje `Bleeding` a ubere 1 durability; při zásahu bloku se zapíchne a lze ji sebrat.
- `ThrownDaggerRenderer` vykresluje skutečný `ItemStack` natočený ve směru letu.
- Placeholder textury pro `silver_ore`, `silver_block`, `silver_ingot`, `silver_nugget`, `silver_sword` a `silver_dagger` byly nahrazeny originálními texturami z `legacy/Supernaturals_Weaponry`.
