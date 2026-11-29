# Rozhodnutí 003: Kompletní questová linie vlkodlaka (Werewolf Questline)

**Stav:** Schváleno / Návrh architektury pro budoucí milníky  
**Datum:** 2026-11-29  
**Vizuální reference:**  
- [WW_questline_diagram.png](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/diagrams/WW_questline_diagram.png) (hlavní schéma questové linie)
- [WW_questline_diagram_older.png](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/diagrams/WW_questline_diagram_older.png) (předchozí verze větvení)

---

## 1. Kontext a herní cíl
Questová linie vlkodlaka slouží jako příběhový, morální i gameplayový oblouk provázející hráče od prvního setkání s lykantropií, přes volbu morální cesty, až po konfrontaci s organizovanou hrozbou v podobě lovců (Hunters).

Tento dokument zachycuje přesnou strukturu jednotlivých etap, vazeb, podmínek splnění a odměn bez nutnosti okamžité Java implementace questového systému v tomto milníku.

---

## 2. Fáze 1: Úvod a nákaza (Inception & Awakening)

```
[Crafted Codex]
       │
  ┌────┴────────────────────────┐
  ▼                             ▼
[Bite Transform]      [Voluntary Transform]
                        (Elixire de Lycanis)
  └────┬────────────────────────┘
       ▼
 [Next Fullmoon] (Level 1)
       │
       ▼
[Find Village with werewolf] (Obchod o stránku kodexu)
       │
       ▼
[Sature your hunger] (Zasytit se ve vlčí formě, neumřít hlady)
```

1. **Crafted Codex**:
   - *Podmínka:* Hráč vyrobí Codex Lycanis.
   - *Význam:* Otevírá bránu k lykantropii a zpřístupňuje první kapitoly lore.
2. **Transformační rozcestí (Bite vs. Voluntary)**:
   - **Bite Transform:** Hráč je kousnut cizím vlkodlakem (jiný hráč nebo infikovaný vesničan).
   - **Voluntary Transform:** Hráč dobrovolně vypije *Elixire de Lycanis* a uvalí na sebe lykantropickou kletbu.
3. **Next Fullmoon (První úplněk - Level 1)**:
   - *Podmínka:* Přečkat příchod prvního úplňku od nákazy.
   - *Efekt:* Vynucená první proměna. Odemyká úroveň 1 vlkodlaka, vrozené schopnosti (*Wolf Form*, *Regeneration*, *Toxin Resistance I*) a počáteční 3 Skill Points (SP).
4. **Find Village with werewolf**:
   - *Podmínka:* Vypátrat vesnici, ve které se ukrývá vlkodlak, a směnou od něj získat chybějící stránku do kodexu.
5. **Sature your hunger**:
   - *Podmínka:* Vlčí forma trpí permanentním dravým hladem; hráč se musí ve vlčí podobě nasytit lovem a během noci neumřít hlady.

---

## 3. Fáze 2: Morální rozdělení (Moral Alignment Branches)

Po nasycení hladu se hráč dostává na zásadní morální křižovatku. Volba stylu hry trvale definuje morální cestu hráče (Good, Neutral, Evil) a odemyká specifické pasivní dary:

```
                         [Sature your hunger]
                                  │
         ┌────────────────────────┼────────────────────────┐
         ▼                        ▼                        ▼
     [Good Path]            [Neutral Path]            [Evil Path]
  (I'm not a killer)     (What have I done!)        (Pure Carnage)
         │                        │                        │
         ▼                        ▼                        ▼
 [I need more food]       [Learn to control]      [Unleash the beast]
         │                        │                        │
         ▼                        ▼                        ▼
[There is no safe place] [How much more can I do?] [Harbinger of Death]
         │                                                 │
  ┌──────┴──────┐                                   ┌──────┴──────┐
  ▼             ▼                                   ▼             ▼
[Beastless] [Camouflage]                         [Carnage]   [Bloodpact]
```

### A. Cesta dobra: Good Path
*Filozofie:* Vlkodlak, který odmítá prolévat nevinnou krev a chrání život.
1. **I'm not a killer**:
   - *Podmínka:* Lovit a zabíjet pouze agresivní nestvůry (moby). Přísný zákaz zabíjení vesničanů nebo hráčů.
2. **I need more food**:
   - *Podmínka:* Zabezpečit udržitelný zdroj obživy — rozmnožit alespoň 4 různé druhy hospodářských zvířat.
3. **There is no safe place**:
   - *Podmínka:* Najít hlídkující lovce (Hunters) a přežít jejich konfrontaci **bez jejich zabití** (útěk / vyhnutí se).
4. **Výběr skrytého pasivního skillu (Good Capstone - hráč volí právě jeden):**
   - **Beastless:** Získává většinu pasivních buffů a odolností z vlčích forem i v základní lidské podobě.
   - *NEBO*
   - **Camouflage:** Zvládá dokonale maskovat vlkodlačí rysy; lovci na hráče nezaútočí, dokud se před nimi nepromění nebo nezaútočí jako první.

---

### B. Neutrální cesta: Neutral Path
*Filozofie:* Trpící vlkodlak bojující se svou vnitřní bestií a hledající rovnováhu.
1. **What have I done!**:
   - *Podmínka:* Zabít méně než 1 vesničana (výčitky svědomí z nezvládnutého běsnění).
2. **Learn to control**:
   - *Podmínka:* Získat sebekontrolu a dosáhnout úrovně 5 (Level 5).
3. **How much more can I do?**:
   - *Podmínka:* Otestovat limity svých schopností a v boji porazit 50 nepřátelských entit.

---

### C. Cesta zla: Evil Path
*Filozofie:* Krvelačná bestie, která přijala svou zvířeckost a rozsévá teror.
1. **Pure Carnage**:
   - *Podmínka:* Zmasakrovat minimálně 10 vesničanů.
2. **Unleash the beast**:
   - *Podmínka:* Odemknout schopnost *Dire Form* a proměnit se do ní za svitu úplňku.
3. **Harbinger of Death**:
   - *Podmínka:* Najít a zlikvidovat 5 elitních cílů: cizích vlkodlaků, lovců nebo upírů.
4. **Výběr skrytého pasivního skillu (Evil Capstone - hráč volí právě jeden):**
   - **Carnage:** V Dire formě každý zabitý nepřítel, který hráči v boji způsobil poškození, dočasně kumulativně zvyšuje útočné i obranné statistiky.
   - *NEBO*
   - **Bloodpact:** Krevní pakt temnoty odemyká trvalý 1.5× násobič zisku zkušeností (XP) ze všech lykantropů a nadpřirozených bytostí.

---

## 4. Fáze 3: Společný závěr a válka s lovci (Convergence & Climax)

Bez ohledu na zvolenou morální cestu se příběh sbíhá do nevyhnutelné války o přežití proti organizovaným lovcům:

```
[I've gained more power!] (Zabít 5 Hunterů)
            │
            ▼
     [Who are they?] (Zabít Master Huntera)
            │
            ▼
 [I need to make an Army] (Ochočit 10 vlků)
            │
            ▼
      [Find & Kill] (Lokalizovat Hunter Camp)
            │
            ▼
       [War is near] (Zabít 3 velitele kempu -> Odměna +5 SP)
```

1. **I've gained more power!**:
   - *Podmínka:* Porazit 5 běžných lovců v otevřeném světě.
2. **Who are they?**:
   - *Podmínka:* Vypátrat a zabít elitního vůdce průzkumu — *Master Hunter*.
3. **I need to make an Army**:
   - *Podmínka:* Vybudovat vlastní oddanou armádu — ochočit alespoň 10 divokých vlků.
4. **Find & Kill**:
   - *Podmínka:* Vystopovat hlavní opevněné ležení lovců (*Hunter Camp*).
5. **War is near (Finále)**:
   - *Podmínka:* Infiltrovat Hunter Camp a zlikvidovat 3 hlavní velitele kempu (Camp Commanders).
   - *Odměna:* **+5 Skill Points (SP)** a odemčení titulu veterána vlkodlačí války.

---

## 5. Shrnutí vazby na architekturu schopností
- Běžné schopnosti vlkodlaka (28 schopností ve větvích Attack, Defense, Support) jsou pořizovány za běžné body schopností (SP) z levelování.
- Závěrečný quest *War is near* doplňuje k levelovací křivce dalších +5 SP pro investici do vrcholných dovedností.
- Skryté pasivní skilly z morální cesty (*Beastless*, *Camouflage*, *Carnage*, *Bloodpact*) jsou exkluzivní per-player odměny vázané na pole `PlayerProgression.moralPath`.
