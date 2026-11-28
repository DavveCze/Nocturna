# Nocturna: Herní a technická specifikace vlkodlačího archetypu

Tento dokument definuje konkrétní designová a technická rozhodnutí pro implementaci vlkodlaka v módu **Nocturna** (Minecraft 26.1.2, NeoForge, Java 25) na základě analýzy legacy kódu a schválených směrů.

---

## 1. Vizuální transformace hráče (Wolf & Dire Beast Form)

V legacy módu zůstával hráč v běžném lidském modelu. V Nocturně přinášíme plnohodnotné vizuální modely s přizpůsobenou kamerou a hitboxem:

```mermaid
stateDiagram-v2
    [*] --> HumanForm: Člověk (Základ)
    HumanForm --> WolfForm: Aktivace Wolf_form (4nohý vlk)
    WolfForm --> HumanForm: Deaktivace / Svítání
    HumanForm --> DireBeastForm: Aktivace Dire_form (Bipedální bestie)
    DireBeastForm --> HumanForm: Deaktivace / Vyčerpání
    WolfForm --> DireBeastForm: Schopnost Bestial_Rage / Úplněk
```

### Formy a jejich vizuální zpracování:
1. **Wolf Form (Čtyřnohá vlčí forma)**:
   - **Model**: Čtyřnohý dravec (rozšířená a vylepšená geometrie vlka).
   - **Kamera & Hitbox**: Snížená výška očí (Eye Height ~0.8m), snížený hitbox (výška 0.85m, šířka 0.6m) umožňující procházet prostory o výšce 1 bloku.
   - **Animace**: Plynulý běh po čtyřech, skok, kousnutí při útoku, usednutí.
2. **Dire Beast Form (Bipedální vlkodlačí bestie)**:
   - **Model**: Masivní dvoumetrová bipedální bestie s vypracovanou anatomií ramen, drápy a vlčí hlavou.
   - **Kamera & Hitbox**: Zvýšená výška očí (Eye Height ~2.3m), hitbox výška 2.4m, šířka 0.9m.
   - **Animace**: Masivní běh v předklonu, rozsáhlé máchnutí spáry při útoku, řev (Bestial Rage).

### Technická architektura renderování na NeoForge:
- Server autoritativně spravuje stav formy hráče v `AttachmentType<PlayerTransformationData>`.
- Síťový packet synchronizuje stav formy všem hráčům v render distance.
- Klientský render layer zachytí `RenderPlayerEvent.Pre` a při aktivní formě přesměruje vykreslení na dedikovaný entity model bez zbytečného rušení vanilkového skinu.

---

## 2. Strom schopností: 3 větve + Morální cesta Codexu

### Architektura větví (Attack | Defense | Support)
Celkem 19 schopností zreorganizovaných do přehledného a vyváženého stromu:

```
[Útok / Attack]
  Strength I (1) ➔ Dire Form (2) ➔ Strength II (2) ➔ Strength III (3)
       │                                     │
       ▼                                     ▼
  Rending Slashes (3) ➔ Bloodlust (3)   Bleeding (3)
       │                                     │
       └─────────────────┬───────────────────┘
                         ▼
                 Bestial Rage (5)

[Obrana / Defense]
  Survival Instinct (2) ➔ Armor I (2) ➔ Armor II (3) ➔ Armor III (3)
                                │
                                └────────────────────┐
                                                     ▼
                                            Hyper Armor (5)

[Podpora / Support]
  Regeneration (0) ➔ Faster Regeneration (1)
  Poison Reduction I (0) ➔ Poison Reduction II (3) ➔ Wither Reduction (3)
                                                     │
                                                     ▼
                                            Hyper Armor (společný vrchol)
```

### Bodová ekonomika (Point Budget):
- **Zisk bodů**: Level 1 až 10 (1 bod za každou úroveň 2–9, 3 body na 10. úrovni = celkem **11–12 bodů**).
- **Strategie volby**:
  - *Specializace*: Plné vymasterování jedné větve (např. útočné větve s Bestial Rage) spotřebuje většinu bodů, zbude pouze na 1–2 základní perky z jiných větví.
  - *Hybrid*: Vyvážené rozdělení (např. Strength II + Armor II + Poison Reduction II) bez přístupu k vrcholovým schopnostem (Bestial Rage / Hyper Armor).

### Propojení s Codexem Lycanis (Morální větvení):
Codex Lycanis slouží jako příběhový deník a duchovní průvodce. Zaznamenává volby hráče a nabízí dva morální směry:
1. **Cesta Bestie (Feral Path)**:
   - Hráč se podvoluje zvířecímu instinktu, hoduje na syrovém mase a loví za úplňku.
   - Bonusy: Zvýšený dosah a rychlost v útočné větvi, delší trvání Bestial Rage.
   - Daň: Vyšší hlad, riziko ztráty kontroly a nedobrovolné přeměny v noci.
2. **Cesta Řádu / Kontrolovaná (Noble / Controlled Path)**:
   - Hráč si zachovává lidskou čest, chrání vesničany a krotí zuřivost meditací s léčivými bylinami.
   - Bonusy: Zvýšená odolnost v obranné a podpůrné větvi, schopnost přeměnit se zpět na vůli i za úplňku.
   - Daň: Mírně nižší maximální poškození v bestiální formě.

---

## 3. Zbraňové mechaniky a systém Krvácení (Bleeding)

### Stříbro (Silver): Čisté poškození v jednom zásahu
- **Problém starého módu**: Starý kód volal dodatečný `attackEntityFrom` při každém úderu, což způsobovalo 2x zvuk zásahu, dvojitý knockback a lagování hit invulnerability ticků.
- **Řešení v Nocturně**:
  - Zásah stříbrnou zbraní detekujeme v `LivingDamageEvent.Pre`.
  - Pokud cíl má tag/atribut `minecraft:undead` nebo `nocturna:supernatural`, poškození se přímo vynásobí ($Poškození \times 2.0$) v rámci **jednoho jediného úderu**.
  - Žádný dvojitý knockback, čistý a uspokojivý bojový zážitek.

### Bílé zlato (White Gold): Průraznost brnění
- Převádí část poškození na typ `DamageType` se značkou `#bypasses_armor`.
- Ideální volba proti těžce obrněným cílům a rytířům.

### Krvácení (Bleeding) a Hloubka rány (Wound Depth)
Místo statického 500sekundového debuffu zavádíme dynamický systém vrstveného zranění:

| Stupeň (Wound Depth) | Název | Interval poškození | Efekt na oběť | Trvání |
| :---: | :--- | :---: | :--- | :---: |
| **I** | Škrábnutí | Každých 6 s (1 HP) | Drobné kapky krve, mírné zneklidnění | 25 s |
| **II** | Hluboká rána | Každé 3 s (1 HP) | Zastaví přirozenou regeneraci z plného jídla | 40 s |
| **III** | Těžké krvácení | Každých 1,5 s (1 HP) | Zpomalení běhu (-15 %), zákaz sprintu při prázdném hunger baru | 60 s |
| **IV** | Tepenné krvácení | Každých 0,75 s (1.5 HP) | Zrak se rozmazává, krvavá stopa na zemi (pro stopování vlkodlakem) | Do ošetření |

- **Léčba**:
  - `snweaponry:bandage` (Obvaz): Okamžitě sníží hloubku rány o 2 stupně a zahojí 2–4 HP. Při stupni I–II ránu zcela uzavře.
  - Vlkodlačí regenerace (`Regeneration` / `Faster_Regeneration`): Postupně snižuje hloubku rány automaticky.

---

## 4. Vývojové milníky Nocturna

- **Milník 1 (Současný cíl)**: Kompletní vlkodlačí větev.
  - Data attachments hráče (XP, SP, transformation state, form type).
  - Přeměna (Nákaza vlkem / Elixír ➔ Úplněk ➔ Wolf Form ➔ Dire Beast Form).
  - Vizuální modely Wolf & Beast na NeoForge.
  - Klientské GUI pro strom schopností (Attack, Defense, Support).
  - Vylepšené mechaniky zbraní (Silver single-hit, White Gold piercing, Two-Handed offhand check).
  - Vrstvený Bleeding systém a obvazy.
  - Codex Lycanis s lore úkoly.
- **Milník 2**: Upíří archetyp (Vampires: Codex Lamias, krevní mechanika, netopýří forma, noční vládce).
- **Milník 3**: Lovecký řád (Hunters: kuše, stříbrné pasti, bariéry z popela jeřabin, alchymie).
