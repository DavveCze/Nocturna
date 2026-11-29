# Testovací scénář 005: Druhá přeměna vlkodlaka — Forma běsa (Dire Form) & GeckoLib integrace

Tento dokument slouží jako návod pro ruční verifikaci druhé přeměny vlkodlaka (**Dire Form**, `nocturna:werewolf/dire_form`) a GeckoLib 5 renderování v módu **Nocturna** (Minecraft 26.1.2, NeoForge 26.1.2.130).

---

## 1. Příprava testovacího prostředí

1. Spusťte herního klienta:
   ```bash
   ./gradlew runClient
   ```
2. Vytvořte nebo načtěte testovací svět s povolenými cheaty (operátorská práva).
3. Nastavte hráče jako vlkodlaka a přidejte body schopností:
   ```mcfunction
   /nocturna set @p werewolf
   /nocturna points @p add 10
   ```
4. Otevřete strom schopností klávesou **K**:
   - V útočné větvi (Attack) odemkněte:
     1. *Síla I (Strength I)* [Cena: 1 SP]
     2. *Forma běsa (Dire Form)* [Cena: 2 SP]
5. Ověřte výchozí nastavení kláves v Options -> Controls -> Key Binds (kategorie Nocturna):
   - **J**: Přeměna do vlkodlaka (Wolf Form)
   - **G**: Přeměna do Dire formy (Dire Form)
   - **K**: Otevřít strom schopností
   - **R**: Aktivovat schopnost

---

## 2. Testovací scénáře

### Scénář 1: Přeměna příkazem `/nocturna form <hráč> dire`
1. Spusťte příkaz:
   ```mcfunction
   /nocturna form @p dire
   ```
2. **Očekávaný výsledek**:
   - V chatu se zobrazí: *„Hráč <jméno> přeměněn do dire_form.“*.
   - Hráč se okamžitě přepne do Dire Form.
   - Pohled z třetí osoby (**F5**): místo lidského modelu hráče se vykresluje vlastní mohutný 3D model `werewolf_beast` s texturou `werewolf_beast.png`.

---

### Scénář 2: Klávesové ovládání (Klávesa G)
1. V lidské formě stiskněte klávesu **G**:
   - Hráč se přemění do **Dire Form**.
2. V Dire formě stiskněte znovu klávesu **G**:
   - Hráč se vrátí zpět do lidské formy (**Human Form**).
3. Přeměňte se do Wolf Form stisknutím **J**:
   - Hráč je ve čtyřnohé vlčí formě (AdultWolfModel).
4. Ve vlčí formě stiskněte klávesu **G**:
   - Hráč se přímo přepne z Wolf Form do **Dire Form** (přičemž staré atributy vlka se bezpečně odeberou a nahradí atributy Dire Form).
5. V Dire formě stiskněte **J**:
   - Hráč se přímo přepne z Dire Form do **Wolf Form**.

---

### Scénář 3: Ověření atributů a statusových efektů
1. Přeměňte se do Dire Form.
2. Zkontrolujte statistiky hráče:
   - **Max Health**: +15.0 HP (+7.5 srdíček; hráč je při transformaci o tuto hodnotu doléčen).
   - **Armor**: +10.0 (zobrazí se 5 plných štítů brnění na ukazateli výstroje).
   - **Attack Damage**: +2.0 (přičte se k základní síle útoku beze zbraně).
   - **Movement Speed**: +20 % (multiplied base; hráč se pohybuje znatelně rychleji).
   - **Knockback Resistance**: +30 % (odolnost proti odhození při zásahu).
3. Ověřte periodické efekty a regeneraci:
   - Vlkodlak má **garantovanou pasivní regeneraci**, která funguje nepřetržitě i při hladovění (0 hunger bodů) nebo efektu Hladu (přímé doplňování zdraví každé 2 sekundy).
   - V **Dire Form** je tato pasivní regenerace **vždy o +1 úroveň vyšší** než v ostatních formách (minimálně Regenerace II, při odemčeném Faster Regeneration dokonce Regenerace III).
   - Hunger efekt se aplikuje jemně a periodicky (nepřerušuje ani neresetuje regenerační cykly).
4. Návrat do lidské formy (stisknutím **G** nebo `/nocturna form @p human`):
   - Všechny atributy (zdraví, brnění, poškození, rychlost, knockback rezistence) se okamžitě a čistě vrátí na výchozí hodnoty.
   - Efekt Hunger se okamžitě odebere.
   - Pokud zdraví přesahuje lidské maximum (20 HP), ořízne se bezpečně na maximum bez chyb.

---

### Scénář 4: Hitbox a výška očí (EntityEvent.Size & F3 + B)
1. Přepněte zobrazení hitboxů pomocí **F3 + B**.
2. **Lidská forma**:
   - Šířka 0.6 m, výška 1.8 m, výška očí 1.62 m.
3. **Dire Form**:
   - **Ve stoje**: Šířka **0.9 m**, výška **2.4 m**, výška očí **2.2 m** (hráč potřebuje otvor min. 2.5–3 bloky).
   - **Při plížení (Shift)**: Šířka **0.9 m**, výška klesne na **1.5 m**, výška očí plynule klesne na **1.3 m**.
   - Hráč tak může po čtyřech prolézt pod překážkami o výšce 1.6–2.0 bloků a kamera plynule kopíruje hlavu modelu na všech čtyřech.
4. **Návrat do lidské formy**:
   - Hitbox se okamžitě obnoví na 0.6 x 1.8 m a hráč opět bez problémů projde standardními dveřmi.

---

### Scénář 5: GeckoLib animace a rotace hlavy / těla
1. Přepněte pohled kamery na třetí osobu (**F5**).
2. **Klidový stav (Idle)**:
   - Pokud hráč stojí o samotě, přehrává se smyčka `animation.werewolf_beast.idle` (dýchání, jemné pohyby paží a ocasu).
3. **Pohyb (Walk / Run)**:
   - Rozběhněte se libovolným směrem:
   - Plynule naskočí bipedální animace chůze `animation.werewolf_beast.walk`.
4. **Plížení a čtyřnohý pohyb (Sneak & Crouch Walk)**:
   - Podržte **Shift** na místě:
     - Model plynule bez záškubů přejde na všechny čtyři do vyčkávacího postoje `animation.werewolf_beast.sneak`.
     - Lokty a paže zůstávají pevně spojené v kloubech (žádné vykloubení ani flickování rukou).
     - Kamera klesne do snížené polohy očí (1.3 m).
   - Držte **Shift** a pohybujte se (**W / A / S / D**):
     - Místo pouhého klouzání po zemi model plynule přechází do čtyřnohého plíživého běhu/chůze `animation.werewolf_beast.sneak_walk`, kde všechny čtyři končetiny synchronně kráčí v diagonálním quadrupedním cyklu.
5. **Ostražitost při přiblížení bytostí (Aware)**:
   - Když stojíte na místě a do vašeho okruhu 15 bloků **vstoupí první entita** (hráč, monstrum, zvíře):
     - Jednorázově se aktivuje 6sekundová animace ostražitosti `animation.werewolf_beast.aware` (vlkodlak nastraží uši, pootočí se a větří okolí), po které se vrátí k běžnému klidu.
     - Resetuje se po odchodu entit z radiusu; aktivace má cooldown 10 sekund.
     - **Pohled z 1. osoby**: Pokud jste v 1. osobě a blíží se jiný **hráč**, nad lištou inventáře se zobrazí diskrétní varování: *„Někdo se blíží...“*.
6. **Vytí na noční oblohu (Night Sky Howl)**:
   - V noci vyjděte pod otevřené nebe a zadívejte se přímo na noční oblohu (pohled vzhůru pod úhlem >= 45°).
   - Pokud takto setrváte **3 sekundy**:
     - Vlkodlak zakloní hlavu a spustí dramatické vytí `animation.werewolf_beast.howl` (otevírání čelisti, záklon trupu).
     - Zazní hluboký vlčí zvuk vytí (`SoundEvents.WOLF_SOUNDS`), který se bezpečně přehraje bez jakýchkoliv pádů.
7. **Bojové animace (Attack Paws & Bite)**:
   - **Útok ve stoje (kliknutí levým tlačítkem)**:
     - Přehraje se silný útok tlapami `animation.werewolf_beast.attack_paw` (švihnutím paže s vyceněnými drápy a náklonem trupu).
   - **Útok při plížení na čtyřech (Shift + kliknutí)**:
     - Přehraje se útočné kousnutí tlamou `animation.werewolf_beast.attack_bite` (výpad hlavy a krku vpřed, široké rozevření čelistí a sklapnutí tlamy).
     - Dosah útoku (`Attributes.ENTITY_INTERACTION_RANGE`) je na čtyřech automaticky snížen o 10 % (`-0.10 ADD_MULTIPLIED_BASE`), což věrně odpovídá kratšímu dosahu kousnutí oproti máchnutí mohutnými tlapami.
8. **Rotace hlavy**:
   - Otáčejte myší do stran i nahoru/dolů:
   - Hlava modelu se dívá přesně ve směru pohledu hráče (plynulý yaw i pitch), bez jakéhokoliv přetáčení dozadu či deformace.
6. **Otáčení kamery a pohled**:
   - Hýbejte myší nahoru/dolů a do stran:
   - Kost hlavy (`head`) se správně natáčí v horizontální i vertikální ose dle pohledu hráče.
   - Tělo se plynule natáčí za směrem chůze hráče (`bodyRot`).

---

### Scénář 6: Bezpečnost při smrti a znovuzrození (Respawn & Disconnect)
1. V Dire formě se nechte zabít (např. `/kill` nebo pád do lávy).
2. Klikněte na **Respawn**:
   - Hráč se respawnuje v **lidské formě** (`nocturna:human`).
   - Žádné modifikátory Dire Form nezůstávají na nové hráčské entitě viset.
   - Hitbox je korektních 0.6 x 1.8 m.
3. Přeměňte se do Dire Form a odpojte se ze světa (Save & Quit to Title).
4. Znovu se do světa připojte:
   - Persistentní data attachment uchovávají stav formy.
   - Transient modifikátory a hitbox se korektně obnoví bez resetu úrovně či bodů.
