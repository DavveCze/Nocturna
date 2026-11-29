# Rozhodnutí 004: Finální definice schopností Support větve vlkodlaka

- **Datum:** 2026-11-29
- **Stav:** Schváleno (Approved)
- **Kontext:** Definice herních mechanik, specifikace a lore pro 12 schopností podpůrné větve (Support Branch) vlkodlaka v módu **Nocturna** (Minecraft 26.1.2, NeoForge).

---

## 1. Architektura a strom Support větve

Podpůrná větev (Support Branch) se zaměřuje na smysly, interakci se světem, smečkovou dynamiku a kontrolu nad lykantropickou kletbou. Strom se skládá ze společného kmene (Tier 1–3) a trojitého vzájemně se vylučujícího rozcestí (Tier 4–6):

```
                        [Tier 1: night_prowler] (Cost: 1 SP)
                                   │
                        [Tier 2: pack_spirit] (Cost: 2 SP)
                                   │
                    [Tier 3: unpleasant_presence] (Cost: 2 SP)
                                   │
        ┌──────────────────────────┼──────────────────────────┐
        ▼                          ▼                          ▼
 [Linie A: Smečka]        [Linie B: Stopař]        [Linie C: Harmonie]
 (support_split_a)        (support_split_b)        (support_split_c)
        │                          │                          │
[Tier 4: born_leader]    [Tier 4: bestial_instincts][Tier 4: human_metabolism]
  (Cost: 3 SP, Pasivní)    (Cost: 3 SP, Pasivní)    (Cost: 3 SP, Pasivní)
        │                          │                          │
[Tier 5: wolf_master]    [Tier 5: bury]           [Tier 5: moon_servant]
  (Cost: 3 SP, Pasivní)    (Cost: 3 SP, Aktivní)    (Cost: 3 SP, Pasivní)
        │                          │                          │
[Tier 6: alpha_strike]   [Tier 6: tracking]       [Tier 6: voluntary_shapeshifter]
  (Cost: 5 SP, Aktivní)    (Cost: 5 SP, Aktivní)    (Cost: 5 SP, Pasivní)
```

---

## 2. Společný kmen (Shared Trunk — Tiers 1 až 3)

### 1. `nocturna:werewolf/night_prowler` (Noční lovec)
- **Typ:** Pasivní
- **Tier:** 1 (Cena: 1 SP)
- **Prerekvizity:** Žádné (vstupní uzel Support větve)
- **Herní efekt:**
  - Hráč získává permanentní efekt **Noční vidění (Night Vision)** bez zkreslení barevného spektra.
  - Aktivní v lidské i vlčí formě; umožňuje orientaci v temných lesích a jeskyních.

### 2. `nocturna:werewolf/pack_spirit` (Duch smečky)
- **Typ:** Pasivní
- **Tier:** 2 (Cena: 2 SP)
- **Prerekvizity:** `night_prowler`
- **Herní efekt:**
  - Pokud se v okruhu 16 bloků nachází jiný spřátelený vlkodlak (hráč se stejným archetypem), oba získávají smečkový bonus:
    - +10 % rychlost pohybu (`MOVEMENT_SPEED`).
    - Zvýšená regenerace při společném boji.
  - Škáluje se s velikostí smečky (max. bonus při 3+ vlkodlacích).

### 3. `nocturna:werewolf/unpleasant_presence` (Dravá přítomnost)
- **Typ:** Pasivní
- **Tier:** 3 (Cena: 2 SP)
- **Prerekvizity:** `pack_spirit`
- **Herní efekt:**
  - Běžná hospodářská a divoká zvířata (ovce, krávy, prasata, slepice, koně) vycítí predátora.
  - Zvířata v dosahu 8–12 bloků před vlkodlakem instinktivně panikaří a utíkají (AI goal paniky / avoid player), jako by byl hráč vlkem.

---

## 3. Linie A: Vůdce smečky (support_split_a)

*Tato linie se zaměřuje na ovládání a bojovou koordinaci s vlky.*

### 4. `nocturna:werewolf/born_leader` (Rozený vůdce)
- **Typ:** Pasivní
- **Tier:** 4 (Cena: 3 SP)
- **Prerekvizity:** `unpleasant_presence` (skupina `support_split_a`)
- **Herní efekt:**
  - Všichni hráčem ochočení vlci (`Wolf`) v okruhu 20 bloků získávají trvalou auru posílení:
    - +20 % k maximálnímu zdraví a poškození útoku.
    - Odolnost proti odhození (Knockback Resistance).

### 5. `nocturna:werewolf/wolf_master` (Pán vlků)
- **Typ:** Pasivní
- **Tier:** 5 (Cena: 3 SP)
- **Prerekvizity:** `born_leader`
- **Herní efekt:**
  - Hráč rozumí zvířecím instinktům a dokáže divokého vlka ochočit okamžitě i bez použití kostí (pravým kliknutím prázdnou rukou nebo jakýmkoliv masem).
  - Vlci vůči hráči nikdy nejsou agresivní, ani když hráč zaútočí v blízkosti jejich revíru.

### 6. `nocturna:werewolf/alpha_strike` (Úder alfa samce)
- **Typ:** Aktivní
- **Tier:** 6 (Cena: 5 SP, Vrchol linie A)
- **Prerekvizity:** `wolf_master`
- **Herní efekt:**
  - Hráč zavolá táhlým vytím smečku stínových / spektrálních vlků.
  - Vyvolá 3 až 5 dočasných divokých vlků, kteří se okamžitě vrhnou na označený nebo nejbližší nepřátelský cíl s prioritou eliminace.
  - Vlci po 20 sekundách (nebo po zabití cíle) mizí.

---

## 4. Linie B: Dravý stopař a přežití (support_split_b)

*Tato linie rozvíjí smysly, stopování kořisti a teritoriální skrýše.*

### 7. `nocturna:werewolf/bestial_instincts` (Šelmí instinkty)
- **Typ:** Pasivní
- **Tier:** 4 (Cena: 3 SP)
- **Prerekvizity:** `unpleasant_presence` (skupina `support_split_b`)
- **Herní efekt:**
  - V noci a zejména za plného měsíce získává hráč citelné bonusy k obratnosti a vnímání:
    - Vyšší skok (+1 stupeň Jump Boost v noci).
    - Zvýšené poškození ze zálohy (sneak attack z boku či zezadu).

### 8. `nocturna:werewolf/bury` (Zahrabat kořist)
- **Typ:** Aktivní
- **Tier:** 5 (Cena: 3 SP)
- **Prerekvizity:** `bestial_instincts`
- **Herní efekt:**
  - Hráč může aktivovat schopnost na pevném přírodním bloku (hlína, tráva, písek, štěrk) a ukrýt do země zásoby či předměty (blok se chová jako skrytá truhla s inventářem).
  - Skrýš je pro ostatní hráče vizuálně nerozeznatelná od běžného terénu.
  - Vlastníkovi se pozice zahrabané skrýše vizuálně označuje stoupajícím pachovým paprskem (beacon particle ray), aby své zásoby vždy spolehlivě našel.

### 9. `nocturna:werewolf/tracking` (Stopování)
- **Typ:** Aktivní / Pasivní
- **Tier:** 6 (Cena: 5 SP, Vrchol linie B)
- **Prerekvizity:** `bury`
- **Herní efekt:**
  - **Pasivní složka:** Všichni nepřátelé trpící efektem Krvácení (`nocturna:bleeding`) v dosahu 48 bloků pro hráče jasně září přes stěny a překážky (Glowing / outline efekt).
  - **Aktivní složka:** Umožňuje „navětřit“ a stopovat vybraný druh mobů nebo konkrétní kořist v širokém okolí, zvýraznit jejich pachovou stopu a označit je zářením.

---

## 5. Linie C: Harmonie a ovládnutí kletby (support_split_c)

*Tato linie směřuje k sebekontrole, překonání zvířecích omezení a vědomé volbě proměny.*

### 10. `nocturna:werewolf/human_metabolism` (Lidský metabolismus)
- **Typ:** Pasivní
- **Tier:** 4 (Cena: 3 SP)
- **Prerekvizity:** `unpleasant_presence` (skupina `support_split_c`)
- **Herní efekt:**
  - Ruší vlkodlačí omezení zažívacího traktu (které jinak nutí vlkodlaka konzumovat výhradně syrové maso pod hrozbou nevolnosti z pečiva a vařených jídel).
  - Hráč může v lidské i vlčí formě jíst veškeré pokrmy bez negativních vedlejších účinků a s plnou výživovou hodnotou.

### 11. `nocturna:werewolf/moon_servant` (Služebník luny)
- **Typ:** Pasivní
- **Tier:** 5 (Cena: 3 SP)
- **Prerekvizity:** `human_metabolism`
- **Herní efekt:**
  - Zkrocení kletby nucené proměny.
  - Přeměna do vlčí formy za soumraku a při úplňku již není povinná a vynucená; hráč si zachovává lidskou podobu a mysl, pokud se sám nerozhodne proměnit.

### 12. `nocturna:werewolf/voluntary_shapeshifter` (Vědomý kožoměnec)
- **Typ:** Pasivní
- **Tier:** 6 (Cena: 5 SP, Vrchol linie C)
- **Prerekvizity:** `moon_servant`
- **Herní efekt:**
  - Absolutní mistrovství metamorfózy.
  - Hráč se může přeměnit do vlčí podoby (a zpět do člověka) kdykoliv podle vlastní vůle — za plného denního světla, v podzemí i nezávisle na měsíční fázi.
