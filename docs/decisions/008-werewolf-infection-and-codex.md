# 008 — Werewolf Infection, Elixir de Lycanis, and Codex Lycanis

## Context
Nocturna needs a complete Survival progression path for becoming a werewolf, replacing command-only testing with organic world drops, crafting, an infection status effect, first-transformation under the full moon, an in-game guide (`Codex Lycanis`), and advancements.

## Decisions

### 1. Wolf Drops (`LivingDropsEvent`)
When a vanilla `Wolf` is killed on the server:
- `nocturna:wolf_fur`: **80% base chance**, drops **1–2** items (+ up to `lootingLevel` bonus).
- `nocturna:wolf_heart`: **15% base chance** (+ 5% per Looting level), drops **1** item.

### 2. Infection Effect (`nocturna:wolf_gift`)
- Category: `MobEffectCategory.NEUTRAL`, color: `0x9B89B3` (silver-purple).
- Duration applied by Elixir: `168000` ticks (7 Minecraft days) so it reliably lasts until the next full moon.
- **3-Tier Escalation (`amplifier 0 → 1 → 2`)**:
  - Grants mild regeneration (`1.0F` every `100 / (amplifier + 1)` ticks) and `+5%` movement speed per tier (`ADD_MULTIPLIED_BASE`).
  - At dusk (`12000..12020` ticks) on non-full-moon days, the amplifier escalates (`0 → 1 → 2`), inflicting `Hunger` (10s, scaling with tier) and a brief seizure (`Nausea` 3s, `Darkness` 3s).

### 3. Elixir de Lycanis (`nocturna:elixir_de_lycanis`)
- Max stack size: `1`, `ItemUseAnimation.DRINK`, use duration: `32` ticks, returns `Items.GLASS_BOTTLE`.
- Shapeless crafting recipe: `nocturna:wolf_heart` + `nocturna:wolf_fur` + `minecraft:ghast_tear` + `minecraft:blaze_powder` + `minecraft:fermented_spider_eye` + `minecraft:glass_bottle`.
- Drinking behavior (server-side):
  - If already a werewolf: sends action-bar message (`message.nocturna.elixir.already_werewolf`), does not alter archetype.
  - If already has `nocturna:wolf_gift`: sends action-bar message (`message.nocturna.elixir.already_infected`).
  - Otherwise:
    - **Always** inflicts severe toxicity: `Poison II` (6s), `Nausea` (10s), `Blindness` (5s), and `Hunger II` (15s).
    - **50% chance** (`NocturnaConstants.ELIXIR_INFECTION_CHANCE`) to contract `nocturna:wolf_gift` (Tier I / amplifier 0, 168000 ticks) with `message.nocturna.elixir.infected`; on failure, no `wolf_gift` is applied and `message.nocturna.elixir.rejected` is shown.

### 4. Painful First Transformation & "Not Worthy" Rule (`WerewolfInfectionRules`)
Pure rule `WerewolfInfectionRules.shouldTriggerFirstTransformation(isWerewolf, hasWolfGift, isOverworld, isNight, isFullMoon)`:
- Triggers **only** when `!isWerewolf && hasWolfGift && isOverworld && isNight && isFullMoon`.
- On trigger (server player tick):
  1. Remove `nocturna:wolf_gift`.
  2. Inflict agony: `Darkness` (5s), `Nausea` (6s), `Slowness II` (4s).
  3. Deal **60% of max HP** (`NocturnaConstants.FIRST_TRANSFORMATION_DAMAGE_RATIO`) as `nocturna:lycanthropy_rejection` damage (bypasses armor). If the player dies from this damage, they do not transform and receive the custom death message.
  4. If the player survives:
     - `TransformationManager.setArchetype(player, NocturnaConstants.ARCHETYPE_WEREWOLF)` (level 1, innate `wolf_form` unlocked).
     - `TransformationManager.transformToWolf(player)`.
     - Store `firstFullMoonTrialDay` in `PlayerProgression`.
     - Play wolf howl sound and send dramatic message (`message.nocturna.werewolf.first_transformation`).
- **"Not Worthy" Rule (`WerewolfInfectionRules.isNotWorthyOnDeath`)**:
  - If a player dies with active `nocturna:wolf_gift`, dies from `nocturna:lycanthropy_rejection`, or dies at any point during their `firstFullMoonTrialDay` full moon night, their werewolf archetype and progression are completely reset back to `HUMAN`, and they receive `message.nocturna.werewolf.not_worthy` upon respawn.

### 5. Codex Lycanis (`nocturna:codex_lycanis`)
- Max stack size: `1`.
- Shapeless crafting recipe: `minecraft:book` + 3× `nocturna:wolf_fur` + `nocturna:wolf_heart`.
- Right-click opens a lightweight client-side `CodexScreen` with 3 pages (Lore, Infection & Full Moon, Forms & Progression).

### 6. Advancements (`data/nocturna/advancement/werewolf/`)
- `root`: "Moon is Calling" — unlocked on obtaining `nocturna:codex_lycanis` or `nocturna:wolf_heart`.
- `my_choice`: "My Choice" — unlocked on gaining `nocturna:wolf_gift` (`effects_changed`).
- `weird_feelings`: "Weird Feelings" — unlocked on first werewolf transformation (granted server-side via `ServerPlayer.getAdvancements().award(...)` or `consume_item` / custom criterion; server-side award guarantees exact trigger).
