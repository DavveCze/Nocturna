# 008 — Manual Testing: Werewolf Survival Infection & Codex

## 1. Wolf Drops
1. Spawn vanilla wolves (`/summon minecraft:wolf`).
2. Kill several wolves in Survival mode (test both without and with Looting III).
3. Verify:
   - `nocturna:wolf_fur` drops frequently (~80%, 1–2+ items).
   - `nocturna:wolf_heart` drops occasionally (~15%, boosted by Looting).

## 2. Codex Lycanis
1. Craft `nocturna:codex_lycanis` from `book` + 3× `wolf_fur` + `wolf_heart`.
2. Verify advancement `Moon is Calling` (`nocturna:werewolf/root`) unlocks.
3. Right-click with `Codex Lycanis` and verify the 3-page `CodexScreen` opens and navigates cleanly.

## 3. Elixir de Lycanis & 3-Tier Wolf's Gift
1. Craft `nocturna:elixir_de_lycanis` from `wolf_heart` + `wolf_fur` + `ghast_tear` + `blaze_powder` + `fermented_spider_eye` + `glass_bottle`.
2. Drink it as a human:
   - Returns `minecraft:glass_bottle`.
   - Always inflicts `Poison II` (6s), `Nausea` (10s), `Blindness` (5s), and `Hunger II` (15s).
   - 50% chance: applies `nocturna:wolf_gift` (Tier I / amplifier 0, 7 MC days) and unlocks `My Choice` (`nocturna:werewolf/my_choice`).
   - 50% chance: no `wolf_gift`, shows rejection message on action bar.
3. Wait until dusk (`12000` ticks) on a non-full-moon day:
   - `wolf_gift` escalates (`0 → 1 → 2`) with `Hunger`, `Nausea` (3s), and `Darkness` (3s).

## 4. Painful First Full Moon & "Not Worthy" Rule
1. Set time to full moon night (`/time set 14000`, day 0).
2. With full HP:
   - Player suffers `Darkness` (5s), `Nausea` (6s), `Slowness II` (4s) and takes **60% max HP** `nocturna:lycanthropy_rejection` damage (bypasses armor).
   - Surviving transforms the player into `nocturna:werewolf` (`wolf_form`) and stores `firstFullMoonTrialDay`.
3. With low HP (<= 60% max HP):
   - Transformation kills the player with custom death message (*"%1$s was rejected by the Wolf's Gift"* / *"%1$s nebyl hoden vlčí krve"*).
   - Upon respawn, player is reset to `HUMAN` and receives the "Not Worthy" message.
4. Dying during the first full moon night also resets the player to `HUMAN`, whereas dying on a later day preserves the werewolf archetype.
