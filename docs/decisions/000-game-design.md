# ADR 000: Závazná herní a designová rozhodnutí pro Nocturna v1

- **Datum**: 2026-11-28
- **Stav**: Schváleno (Approved)
- **Kontext**: Přechod z legacy prototypu `Supernaturals_Weaponry` (Forge 1.15.2) na moderní architekturu módu `Nocturna` (NeoForge 26.1.2, Java 25).

---

## 1. Rozsah v1 (Scope)
- **100% zaměření na vlkodlaka**: První verze módu se soustředí výhradně na kompletní a stabilní vlkodlačí větev – od Codexu Lycanis přes nákazu, úplněk, transformace a schopnosti až po specifické zbraně a předměty.
- **Odložení archetypů**: Archetypy `Vampire` (upír) a `Hunter` (lovec) jsou odloženy do samostatných navazujících milníků. V kódu v1 pro ně nevytváříme žádné nedokončené fragmenty ani prázdné placeholder soubory.

---

## 2. Vizuály přeměny hráče (Transformation Visuals)
- **Wolf_form**: Čtyřnohý vlčí model (`Werewolf_wolf`) se sníženou kamerou a odpovídajícím hitboxem.
- **Dire_form**: Masivní bipedální bestiální model vlkodlaka.
- **Pořadí realizace**: Vizuální modely a animace přeměny se budou implementovat až **po plně funkční a otestované síťové synchronizaci hráčských dat** v multiplayeru (`AttachmentType` + síťové packety), aby byla zaručena autoritativní serverová integrita a stabilita.

---

## 3. Progrese: Strom schopností a Codex Lycanis
- **Dedikované GUI stromu schopností**:
  - Samostatné klientské rozhraní pro vlkodlačí strom rozdělený do 3 větví:
    1. **Attack** (Útok / Ofenzivní zuřivost)
    2. **Defense** (Obrana / Odolnost a houževnatost)
    3. **Support** (Podpora / Přežití, regenerace a redukce debuffů)
  - **Striktní vynucování pravidel**: Schopnosti vyžadují dostatek bodů (`cost`) a splnění předchozích uzlů (`parent`), což server autoritativně kontroluje před každým odemčením.
- **Bodový rozpočet (Point Budget)**:
  - Celkový počet bodů získatelných z levelování je vybalancován tak, aby umožnil:
    - buď **plné dokončení jedné větve** + 1 až 2 schopnosti z ostatních větví,
    - nebo **vyvážené (hybridní) rozdělení** bodů napříč všemi třemi větvemi.
- **Codex Lycanis a morální vývoj**:
  - Kniha neslouží jen jako pasivní návod, ale jako deník morálního a příběhového rozvoje postavy.
  - Nabízí dvě morální cesty v lore:
    - *Cesta Bestie (Feral)*: Podvolení se instinktům a zuřivosti.
    - *Ušlechtilá / Kontrolovaná cesta (Noble/Controlled)*: Krocení šelmy, disciplína a ochrana.
  - Codex je organicky propojen s herním postupem, klíčovými evolucemi a odemykáním specifických vrcholů schopností.

---

## 4. Bojové mechaniky (Combat Mechanics)
- **Stříbro (Silver)**:
  - Přímý multiplikátor poškození proti nemrtvým (`minecraft:undead`) a nadpřirozeným (`nocturna:supernatural`) cílům aplikovaný v rámci **jednoho jediného úderu**.
  - Odstraňuje chybu z legacy verze (dvojitý damage hit způsobující dvojí přehrání zvuku zásahu a dvojitý knockback).
- **Krvácení (Bleeding) & Hloubka rány**:
  - Mechanika vrstveného zranění / počítadla hloubky rány (counter / stacky).
  - Hloubka rány určuje trvání i intenzitu oslabení cíle (zpomalení, potlačení přirozené regenerace, tikání poškození). Účelem není okamžitá smrt, ale postupné vyčerpání a oslabení protivníka.
  - **Léčba**: Plně léčitelné pomocí obvazů (`Bandage`), které ránu zacelí a stabilizují.
