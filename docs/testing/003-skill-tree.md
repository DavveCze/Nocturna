# Testovací scénář 003: Strom schopností (Skill Tree), GUI a pasivní efekty

Tento dokument slouží jako návod pro ruční verifikaci stromu schopností vlkodlaka, klientského GUI se třemi větvemi a funkčních pasivních schopností v módu **Nocturna** (Minecraft 26.1.2, NeoForge).

---

## 1. Příprava testovacího prostředí
1. Spusťte hru s jedním nebo dvěma hráči:
   - **Hráč A** (operátor s archetypem vlkodlaka).
   - **Hráč B** (člověk bez archetypu).

---

## 2. Testovací scénáře

### Scénář 1: Otevření stromu klávesou K
1. **Pokus o otevření jako člověk (Hráč B)**:
   - Hráč B stiskne klávesu **K**.
   - *Očekávaný výsledek*: GUI se neotevře. Nad lištou předmětů (action bar) se zobrazí varovná zpráva: *„Pro otevření stromu schopností musíš být vlkodlak.“*
2. **Otevření jako vlkodlak (Hráč A)**:
   - Nastavte Hráče A: `/nocturna set PlayerA werewolf`.
   - Hráč A stiskne klávesu **K**.
   - *Očekávaný výsledek*:
     - Otevře se přehledné tmavé GUI se třemi větvemi: **ÚTOK (červená)**, **OBRANA (azurová)** a **PODPORA (zelená)**.
     - V záhlaví vidíte aktuální úroveň, XP a body schopností (např. *Level 1 • 0 XP • 0 SP*).
     - Vrozené schopnosti v horním řádku (*Vlčí forma*, *Regenerace*, *Odolnost vůči jedu I*) svítí zeleně se stavem **[✓] Odemčeno**.
     - Ostatní uzly jsou uzamčené šedou barvou s ikonou zámečku **[🔒]**.

---

### Scénář 2: Udělení bodů a odemčení schopností (Server autorita)
1. Přidejte Hráči A testovací body schopností příkazem:
   ```mcfunction
   /nocturna points PlayerA add 5
   ```
2. Otevřete strom schopností klávesou **K**:
   - V záhlaví nyní svítí **5 SP**.
   - Uzel **Síla I** (cena 1 SP) a **Rychlá regenerace** (cena 1 SP) se automaticky rozsvítí zlatou barvou se stavem **[1 SP]** (Dostupné k odemčení).
   - Uzel **Forma běsa (Dire Form)** zůstává uzamčený **[🔒]**, protože ještě nebyla koupena *Síla I*.
3. **Kliknutí na uzel Síla I**:
   - Klikněte myší na uzel *Síla I*.
   - Přehraje se zvuk kliknutí tlačítka.
   - Klient odešle `UnlockAbilityPayload` na server.
   - Server zvaliduje prerekvizity a odečte 1 SP.
   - Uzel *Síla I* okamžitě zezelená na **[✓] Odemčeno** a počet SP klesne na 4.
   - Návazný uzel **Forma běsa** se okamžitě odemkne k nákupu (svítí zlatě [2 SP]) a spojovací linie se rozsvítí!
4. **Kliknutí na Formu běsa (cena 2 SP)**:
   - Klikněte na *Forma běsa*.
   - SP klesne na 2. Forma běsa je odemčena.
   - Rozsvítí se další stupeň: **Síla II**.

---

### Scénář 3: Ověření funkčních pasivních modifikátorů

#### A. Útočné poškození (Síla I až III na ATTACK_DAMAGE)
1. Po odemčení *Síly I* zkontrolujte útočnou sílu hráče:
   ```mcfunction
   /attribute PlayerA minecraft:attack_damage get
   ```
   - *Očekávaný výsledek*: Základní hodnota hráče (1.0) je zvýšena o modifikátor `nocturna:werewolf_strength` na celkových **3.0** (+2 damage).
2. Odemkněte *Sílu II* (cena 2 SP):
   ```mcfunction
   /attribute PlayerA minecraft:attack_damage get
   ```
   - *Očekávaný výsledek*: Modifikátor `nocturna:werewolf_strength` se přepočítá na **+3.0** (celkem **4.0** damage). Původní bonus +2 se čistě nahradil, nedochází k nechtěnému sčítání.

#### B. Houževnatost zbroje (Ztvrdlá kůže I až III na ARMOR_TOUGHNESS)
1. Přidejte body: `/nocturna points PlayerA add 5`.
2. V větvi Obrana odemkněte *Rychlou regeneraci* -> *Instinkt přežití* -> *Ztvrdlou kůži I*.
3. Zkontrolujte houževnatost:
   ```mcfunction
   /attribute PlayerA minecraft:armor_toughness get
   ```
   - *Očekávaný výsledek*: Hráč má bez jakékoliv zbroje aktivní **+2.0 Armor Toughness**.
4. Odemkněte *Ztvrdlou kůži II*:
   - *Očekávaný výsledek*: Hodnota se zvýší na **+4.0 Armor Toughness**.

#### C. Pasivní léčení (Regenerace I a II)
1. Uberte hráči trochu zdraví (např. pád z výšky).
2. Jako vlkodlak se základní odemčenou *Regenerací* sledujte efekty:
   - Hráč periodicky dostává pasivní regenerační impuls (Regeneration I), který doplňuje životy.
3. Po odemčení *Rychlé regenerace*:
   - Pasivní efekt se automaticky upgraduje na **Regeneration II** (léčení je znatelně rychlejší).

---

### Scénář 4: Persistence a bezpečnost při odpojení a smrti
1. Hráč A má odemčené schopnosti a upravené atributy (+3 damage, +4 toughness).
2. Hráč A se odpojí a znovu připojí (nebo zemře a klikne na Respawn).
3. Ověřte stav po znovuzrození / loginu:
   - `/nocturna info PlayerA`: Všechny odemčené skilly a SP zůstaly zachovány.
   - `/attribute PlayerA minecraft:attack_damage get`: Hodnota 4.0 (+3 damage) je plně funkční a obnovená.
   - Otevřete strom klávesou **K**: Všechny dříve koupené schopnosti zůstávají zelené **[✓]**.
