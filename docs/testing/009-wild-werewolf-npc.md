# 009 — Manuální testovací scénář: Divoký NPC vlkodlak (`nocturna:wild_werewolf`)

## 1. Spawn a denní stav (`HUMAN`)
1. Použij spawn egg `nocturna:wild_werewolf_spawn_egg` nebo `/summon nocturna:wild_werewolf` přes den.
2. Ověř, že se entita vykreslí jako nenápadný vesničan/poutník, volně se prochází a neútočí na hráče.

## 2. Úplněk a přeměna (`DIRE`)
1. Nastav noc a úplněk (`/time set 18000`, fáze měsíce 0).
2. Ověř, že se entita přepne do `Dire_form`, ozve se vlčí vytí, zvětší se hitbox a začne agresivně lovit hráče i vesničany.

## 3. Provokace stříbrem a slabina
1. Přes den zasáhni `WildWerewolfEntity` stříbrnou zbraní (`silver_sword` nebo hozenou `silver_dagger`).
2. Ověř, že dostane 2.5× poškození a okamžitě se promění do `Dire_form`.

## 4. Infekce (`nocturna:wolf_gift`) a dropy
1. Nech se v survivalu pokousat vlkodlakem v `Dire_form` (35 % šance na `nocturna:wolf_gift` + action bar hláška, 25 % šance na `nocturna:bleeding`).
2. Zabij vlkodlaka a ověř dropy: `wolf_fur` (1–3 ks) a `wolf_heart` (40 % šance).

## 5. Spawn ve vesnici
1. Najdi vesnici a sleduj nově generované/spawnované vesničany (případně otestuj opakovaně).
2. Ověř, že se vzácně (~7 %) spawne `nocturna:wild_werewolf` v `HUMAN` stavu místo vesničana, pokud v okruhu 64 bloků už jiný není.
