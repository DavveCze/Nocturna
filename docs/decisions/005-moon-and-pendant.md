# 005 — Měsíční cykly, kontrola přeměny, výbava, jídelníček a Moon Pendant

**Stav:** Schváleno  
**Datum:** 2026-11-29  

---

## 1. Měsíční cyklus a čas (`MoonPhaseHelper`)

- **Noc:** `dayTime % 24000` v rozmezí `12500..23500` (včetně).
- **Úplněk:** `moonPhase == 0` (v Minecraftu odpovídá fázi 0 z `0..7`).
- **Blížící se úplněk:** `moonPhase == 0` a `dayTime % 24000` v rozmezí `11000..12499` (varovné okno před západem slunce v den úplňku).
- **Číslo dne:** `dayTime / 24000L` slouží k per-player sledování denního varování a potlačení úplňku.

---

## 2. Pravidla kontroly přeměny (`TransformationManager` & `CommonPlayerEvents`)

Všechna pravidla jsou serverově autoritativní a per-player:

1. **Creative výjimka:**
   - Pokud `player.isCreative()`, může se přeměnit kdykoliv (nezávisle na levelu, denní době i měsíci), pokud má příslušnou formu (`wolf_form` / `dire_form`) odemčenou.
2. **Survival / Adventure — Úroveň 1–4:**
   - Manuální přeměna klávesou (J / G) je zamčená (zobrazí srozumitelnou hlášku na action baru), pokud hráč nemá `nocturna:werewolf/voluntary_shapeshifter` nebo aktivní nabití z Moon Pendantu (`pendantCharges > 0` spotřebované pravým kliknutím pro dobrovolnou přeměnu mimo noc).
   - Za úplňku se hráč v noci vynuceně promění do `wolf_form` (pokud není v `wolf_form` nebo `dire_form` a nemá potlačení).
3. **Survival / Adventure — Úroveň 5+:**
   - Manuální přeměna klávesou (J / G) funguje každou noc.
   - Za úplňku je přeměna stále vynucená, pokud hráč nemá `nocturna:werewolf/moon_servant` nebo aktivní potlačení z Moon Pendantu (`suppressedFullMoonDay == currentDay`).
4. **Skill `nocturna:werewolf/moon_servant`:**
   - Dovoluje potlačit vynucený úplněk a zůstat v lidské formě.
   - Během noci úplňku aplikuje na hráče v lidské formě daň: `Weakness I` a `Hunger I` (žádná `Blindness` ani `Nausea`).
5. **Skill `nocturna:werewolf/voluntary_shapeshifter`:**
   - Plná svoboda přeměny kdykoliv (i ve dne) a odolnost vůči vynucému úplňku bez postihů.
6. **Varování a odměna za úplněk:**
   - Při blížícím se úplňku obdrží vlkodlak jednou za daný den varování na action bar (*"Měsíc sílí..."*) a jemný zvuk.
   - Při zabití nepřátelského moba v proměněné formě (`wolf_form` nebo `dire_form`) během noci úplňku získá **+50 % bonusových vlkodlačích XP**.
7. **Admin příkaz:**
   - `/nocturna form <hráč> <human|wolf|dire>` zůstává jako admin override.

---

## 3. Shazování výbavy a vlkodlačí jídelníček (pouze Survival/Adventure)

1. **Servání brnění při přeměně (`wolf_form` i `dire_form`):**
   - Běžné lidské brnění se při přeměně strhne a utrpí lehké poškození durability (`max(1, round(maxDamage * 0.05))`).
   - Sundané kusy se přesunou nejdříve do volných slotů v inventáři; na zem se vyhodí (`player.drop`) teprve tehdy, pokud je inventář plný.
   - Během `wolf_form` ani `dire_form` nejde znovu nasadit běžné lidské brnění.
2. **Omezení rukou:**
   - `wolf_form`: může držet maximálně 1 předmět v hlavní ruce; offhand se přesune do inventáře (nebo shodí na zem při plném inventáři).
   - `dire_form`: nemůže držet zbraně ani nástroje — v ruce smí držet pouze jídlo (maso). Nepovolené předměty z hlavní i vedlejší ruky se při přeměně přesunou do inventáře (nebo shodí na zem při plném inventáři).
3. **Vlkodlačí jídelníček (Raw vs. Cooked maso):**
   - Pokud vlkodlak **nemá** odemčený skill `nocturna:werewolf/human_metabolism`:
     - Syrové maso (určené explicitním seznamem/tagem syrových mas) doplní hlad a saturaci na úroveň pečeného masa a odstraní případný efekt `Hunger` ze syrového kuřete.
     - Pečené maso dá jen slabý hlad a saturaci na úroveň syrového masa.
   - S odemčeným `human_metabolism` funguje veškeré jídlo normálně jako u člověka.

---

## 4. Tří-stavový Moon Pendant (`nocturna:moon_pendant`)

- **Data Component `nocturna:pendant_data`:**
  - `Optional<UUID> ownerUuid`
  - `Optional<UUID> pendantId`
  - `boolean boundOnce`
- **Rozšíření `PlayerProgression`:**
  - `Optional<UUID> activePendantId`
  - `int pendantCharges` (max 1)
  - `long suppressedFullMoonDay` (výchozí `-1L`)
- **Tři stavy:**
  1. `UNBOUND` (`boundOnce == false`): bez glintu, tooltip *"Připraven k propojení s měsícem"*. První pravé kliknutí vlkodlakem naváže amulet na jeho `UUID`, vygeneruje `pendantId`, nastaví `boundOnce = true` a přepíše `progression.activePendantId` (starý amulet tím navždy vyhasne).
  2. `BOUND` (vlastník sedí A `pendantId.equals(activePendantId)`): září (`isFoil == true`), tooltip *"Spojeno s tvou duší"* + nabití. Pravé kliknutí spotřebuje 1 nabití a buď potlačí aktuální úplněk na tuto noc, nebo umožní jednu dobrovolnou přeměnu mimo noc. Nabití se obnoví přes noc venku pod měsíčním světlem (nebo admin příkazem).
  3. `EXHAUSTED` / Cizí (`boundOnce == true` a nesedí majitel nebo `activePendantId`): bez glintu, nikdy nejde znovu propojit; tooltip *"Vyhaslý — bez vazby"* (příp. *"Patří jinému vlkodlakovi"*).

---

## 5. Plošné lunární a denní modifikátory (`LunarModifierRules`)

Proměněný vlkodlak (`wolf_form` nebo `dire_form`) v Overworldu dostává serverově autoritativní `AttributeModifier` (`ADD_MULTIPLIED_TOTAL`), aby se nebil s lektvary ani skilly:
- **`FULL_MOON_APEX`** (noc úplňku): `+30 %` `ATTACK_DAMAGE`, `+15 %` `MOVEMENT_SPEED`, `+20 %` `MAX_HEALTH` + jemné měsíční částice (`END_ROD`) každých ~20 ticků.
- **`DAYLIGHT_WEAKENED`** (den mimo Creative): `-20 %` `ATTACK_DAMAGE`, `-15 %` `MOVEMENT_SPEED`.
- **`NEUTRAL`** (`HUMAN`, běžná noc, jiná dimenze nebo den v Creative): všechny lunární/denní modifikátory jsou okamžitě odstraněny (s ošetřením `MAX_HEALTH`, aby aktuální HP nepřesáhlo maximum).
