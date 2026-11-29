# 009 — Divoký NPC vlkodlak (`nocturna:wild_werewolf`)

## Přehled
`nocturna:wild_werewolf` je divoký NPC vlkodlak v Overworldu. Přes den působí jako nenápadný vesničan/poutník (`HUMAN` stav), ale v noci za úplňku nebo při provokaci stříbrnou zbraní se promění do `Dire_form` (`DIRE` stav), loví hráče a vesničany a kousnutím může hráči předat infekci `nocturna:wolf_gift`.

## Varianty kožichu (`WerewolfVariant`)
Inspirováno vanilkovými vlčími variantami podle biomu:
- `PALE` (výchozí / fallback)
- `WOODS` (lesní / dark forest)
- `ASHEN` (sněžná tajga)
- `BLACK` (old growth tajga)
- `CHESTNUT` (tajga)
- `RUSTY` (kopce / savana / badlands)
- `SNOWY` (sněžné biomy)

## Přeměna (`HUMAN` <-> `DIRE`)
- **Přes den bez provokace:** zůstává v `HUMAN` stavu (neutrální AI: `FloatGoal`, `WaterAvoidingRandomStrollGoal`, `LookAtPlayerGoal`, `RandomLookAroundGoal`).
- **V noci za úplňku (Overworld):** přechází do `DIRE` stavu.
- **Provokace stříbrem:** zásah zbraní z tagu `nocturna:silver_weapons` (včetně `ThrownDaggerEntity`) okamžitě vyvolá `DIRE` stav, který trvá po dobu boje / dokud má entita nedávný cíl.
- **Přechod do `DIRE`:** přepne rozměry (`refreshDimensions()`), přehraje zvuk vlčího vytí, zvýší rychlost a útok, aktivuje agresivní AI (`MeleeAttackGoal`, `NearestAttackableTargetGoal` na `Player` a `Villager`).

## Boj, slabina na stříbro a infekce
- **Stříbrná slabina:** zbraně v `nocturna:silver_weapons` způsobují 2.5× poškození (`SilverCombatRules`).
- **Infekce (`nocturna:wolf_gift`):** při zásahu hráče v `DIRE` formě je **35 %** šance na aplikaci `nocturna:wolf_gift` (Tier I), pokud hráč není vlkodlak a ještě nemá `wolf_gift` (+ zpráva na action bar).
- **Krvácení (`nocturna:bleeding`):** při zásahu hráče v `DIRE` formě je **25 %** šance na aplikaci `nocturna:bleeding`.

## Dropy a spawn
- **Dropy:** `nocturna:wolf_fur` (1–3 ks) a `nocturna:wolf_heart` (40 % šance).
- **Biomový spawn:** vzácný spawn přes `neoforge:biome_modifier` v Taize, Old Growth Taiga, Snowy Taiga a Dark Forest (Overworld).
- **Spawn ve vesnicích:** přes `FinalizeSpawnEvent` při spawnu nového `Villager` ve vesnické struktuře (`StructureTags.VILLAGE`) s malou šancí (7 %), pouze pokud v okruhu 64 bloků není jiný `WildWerewolfEntity` a nejedná se o pojmenovaného/obchodovaného vesničana. Spawne se v `HUMAN` stavu s `persistenceRequired = true`.
