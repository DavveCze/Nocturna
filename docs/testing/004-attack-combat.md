# Testovací scénář 004: Bojové mechaniky Attack větve vlkodlaka

Tento dokument slouží jako návod pro ruční verifikaci bojových mechanik útočné větve vlkodlaka v módu **Nocturna** (Minecraft 26.1.2, NeoForge):
- Efekt **Krvácení (`nocturna:bleeding`)** s hloubkou rány (1..4).
- Předmět **Obvaz (`nocturna:bandage`)** a Creative Mode Tab **Nocturna**.
- Pasivní schopnosti: **Bleeding**, **Rending Slashes**, **Bloodlust**.
- Aktivní ultimátní schopnost: **Bestial Rage** se serverovým systémem per-player cooldownů a síťovou synchronizací.

---

## 1. Příprava testovacího prostředí

1. Spusťte herního klienta a svět s operátorem.
2. Nastavte hráče jako vlkodlaka:
   ```mcfunction
   /nocturna set @p werewolf
   ```
3. Přidejte dostatek bodů schopností pro odemčení Attack větve:
   ```mcfunction
   /nocturna points @p add 20
   ```
4. Otevřete strom schopností klávesou **K** a postupně odemkněte útočnou linii:
   - *Síla I* -> *Forma běsa* -> *Síla II*
   - Pro linii A: *Síla III* -> *Krvácení (Bleeding)*
   - Pro linii B: *Trhavé seky (Rending Slashes)* -> *Touha po krvi (Bloodlust)*
   - Vrchol větve: *Bestiální zuřivost (Bestial Rage)*

---

## 2. Testovací scénáře

### Scénář 1: Obvaz (Bandage) a Creative Mode Tab
1. Otevřete Creative inventář:
   - Vyhledejte záložku **Nocturna** (s ikonou obvazu).
   - Záložka obsahuje předmět **Obvaz (`nocturna:bandage`)**.
2. Vyjměte obvaz (ověřte maximální velikost stacku: 16 ks).
3. **Použití při plném zdraví bez krvácení**:
   - Klikněte pravým tlačítkem.
   - *Očekávaný výsledek*: Předmět se nespotřebuje (akce je ignorována).
4. **Použití při zranění**:
   - Zraněte se (např. pádem).
   - Použijte obvaz pravým tlačítkem.
   - *Očekávaný výsledek*: Spotřebuje se 1 ks obvazu, přehraje se zvuk výstroje a vyléčí se 2 až 4 HP (1 až 2 srdíčka).

---

### Scénář 2: Pasivka Bleeding a hloubka rány
1. Spawpněte odolnější entitu (např. Iron Golem nebo Zombie v brnění):
   ```mcfunction
   /summon zombie ~ ~ ~ {NoAI:1b,Health:100f,Attributes:[{Name:"generic.max_health",Base:100f}]}
   ```
2. Zaútočte na cíl zblízka (melee hit):
   - Při zásahu s 10% šancí cíl obdrží statusový efekt **Krvácení (`nocturna:bleeding`)**.
   - Hloubka rány 1 (amplifier 0): tiká každých 6 sekund po 1.0F magického zranění, trvá 10 sekund.
3. Zaútočte opakovaně na již krvácející cíl:
   - Při dalším spuštění šance se hloubka rány zvýší (amplifier +1 až do max 3 = stupeň 4).
   - Stupeň 4 tiká každých 0.75 s a trvá 25 sekund.
4. **Léčba cíle obvazem**:
   - Pokud hráč sám krvácí (např. v PvP), použití obvazu okamžitě efekt krvácení zruší a zacelí ránu.

---

### Scénář 3: Rending Slashes (Ničení zbroje)
1. Spawpněte entitu s nasazeným brněním:
   ```mcfunction
   /summon zombie ~ ~ ~ {NoAI:1b,ArmorItems:[{id:"minecraft:iron_boots",count:1},{id:"minecraft:iron_leggings",count:1},{id:"minecraft:iron_chestplate",count:1},{id:"minecraft:iron_helmet",count:1}]}
   ```
2. Zaútočte na zombie zblízka.
3. *Očekávaný výsledek*:
   - Zkontrolujte durabilitu brnění cíle.
   - Náhodný nasazený kus brnění ztratí durabilitu (s 2.5% šancí na trojnásobné poškození).
   - Nedochází k žádnému duplikování předmětů ani pádu hry na prázdných slotech.

---

### Scénář 4: Bloodlust (Obnova hladu v boji)
1. Snižte svůj hlad (např. sprintem či efektem Hunger):
   ```mcfunction
   /effect give @p hunger 5 20
   ```
2. Zaútočte na libovolnou entitu.
3. *Očekávaný výsledek*:
   - Hráč získá +1 food (hlad) a +0.3f saturaci.
   - Při rychlém klikání nedochází ke spamu – interní serverový cooldown je 1 sekunda (20 ticků).

---

### Scénář 5: Aktivní schopnost Bestial Rage a cooldowny
1. **Aktivace klávesou R**:
   - Stiskněte klávesu **R** (výchozí pro `key.nocturna.activate_ability`).
   - *Očekávaný výsledek*:
     - Na akční liště se zobrazí zpráva: *„Bestiální zuřivost aktivována!“*.
     - Hráč obdrží na 15 sekund (300 ticků) buff: **+8 % útočné poškození, +8 % rychlost pohybu, +8 % rychlost útoku**.
     - Hráč obdrží krátkou slepotu (Blindness ~4.5 s) a silný hlad (Hunger 15 s) dle legacy designu.
2. **Pokus o aktivaci na cooldownu**:
   - Znovu stiskněte klávesu **R**.
   - *Očekávaný výsledek*:
     - Schopnost se nespustí.
     - Na akční liště se zobrazí: *„Schopnost je na cooldownu (zbývá X s)“*.
3. **Ověření per-player cooldownu a úklidu**:
   - Cooldown trvá celkem 45 sekund (900 ticků).
   - Po 15 sekundách aktivní modifikátory Bestial Rage bezpečně vyprší a odstraní se.
   - Po 45 sekundách je schopnost připravena k dalšímu použití.
   - Pokud hráč zemře v době trvání buffu, po respawnu jsou modifikátory čistě odstraněny bez duchů v atributech.
   - Během cooldownu server synchronizuje data klientovi efektivně (při spuštění, 1× za sekundu a při vypršení, nikdy ne 20× za sekundu).
