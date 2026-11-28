# Testovací scénář 002: Klávesa J, vizuál vlčí formy a 1-blokový hitbox

Tento dokument slouží jako návod pro ruční verifikaci přepínání formy klávesou, čtyřnohého vlčího modelu a zmenšeného hitboxu v módu **Nocturna** (Minecraft 26.1.2, NeoForge).

---

## 1. Příprava testovacího prostředí
1. Spusťte hru se dvěma připojenými klienty (nebo lokální LAN / dedikovaný server):
   - **Hráč A** (operátor s archetypem vlkodlaka).
   - **Hráč B** (člověk bez schopností).
2. Připravte v herním světě testovací překážku:
   - Tunel o výšce přesně **1 blok** (podlaha z kamene/hlíny, nad ní ve výšce 1 bloku strop z pevných bloků), kterým normální hráč vestoje neprojde (normální hráč má výšku 1.8 bloku).

---

## 2. Testovací scénáře

### Scénář 1: Přepínání klávesou J (Client -> Server autorita)
1. **Ověření záporného stavu (člověk bez schopností)**:
   - Hráč B (člověk) stiskne klávesu **J**.
   - *Očekávaný výsledek*: Nestane se vůbec nic. Server požadavek zahodí, protože hráč nemá odemčenou schopnost `nocturna:werewolf/wolf_form`.
2. **Aktivace vlkodlaka u Hráče A**:
   - Operátor nastaví Hráče A:
     ```mcfunction
     /nocturna set PlayerA werewolf
     ```
   - Tím se Hráči A odemkne schopnost `nocturna:werewolf/wolf_form`.
3. **Stisk klávesy J u Hráče A**:
   - Hráč A stiskne klávesu **J**.
   - Klient odešle `ToggleFormPayload` na server.
   - Server ověří archetyp a skill, přepne formu a rozešle synchronizaci.
   - Hráč A okamžitě získá +10 HP (5 plných srdíček navíc), +15 % rychlost a kamera plynule klesne na výšku očí vlka (0.7).
4. **Návrat zpět do lidské podoby**:
   - Hráč A stiskne klávesu **J** znovu.
   - Hráč A se vrátí do lidské podoby, bonusové atributy se odeberou a rozměry i výška očí kamery (1.62) se okamžitě vrátí na standardní lidskou výšku (bez nutnosti měnit pózu nebo vlézat do šachty).

---

### Scénář 2: Vizuál v pohledu třetí osoby (F5)
1. Hráč A stiskne **J** pro přeměnu do vlčí formy.
2. Hráč A stiskne klávesu **F5** pro pohled zvenčí (Third-Person View):
   - *Očekávaný výsledek*:
     - Místo lidského modelu (Alex/Steve) se vykresluje plnohodnotný **čtyřnohý vlk**.
     - Model používá tmavou werewolf texturu z legacy projektu (`textures/entity/werewolf/wolf_form.png`).
     - **Rotace těla a hlavy**: Když se hráč rozhlíží nahoru/dolů a do stran, hlava vlka plynule sleduje směr pohledu kamery.
     - **Animace pohybu**: Při chůzi nebo sprintu se všechny 4 nohy i ocas plynule pohybují podle rychlosti hráče.
     - **Skrčení (Shift)**: Při držení Shiftu vlk zaujme sedící / skrčenou pózu.

---

### Scénář 3: Hitbox a prolezení 1-blokovou mezerou
1. V lidské podobě se Hráč A pokusí vejít do 1-blokové mezery (bez plazení po břiše).
   - *Výsledek*: Neprojde (výška hráče je 1.8 bloku).
2. Hráč A stiskne **J** a přemění se do vlčí formy.
3. Hráč A stiskne klávesovou zkratku **F3 + B** pro zobrazení hitboxů:
   - *Očekávaný výsledek*:
     - Bílý rámeček hitboxu se zmenší: šířka **0.6**, výška **0.85**.
     - Červená linka výšky očí klesne na úroveň **0.7** (kamera se znatelně sníží k zemi jako u čtyřnohého zvířete).
4. Hráč A vkročí do 1-blokového tunelu:
   - *Očekávaný výsledek*: Vlk tunelem normálně **vzpřímeně projde nebo proběhne bez nutnosti plazit se**, protože jeho výška 0.85 bloku je menší než 1 celý blok.

---

### Scénář 4: Multiplayer synchronizace a pohled druhého hráče
1. Hráč B (člověk) stojí a dívá se na Hráče A.
2. Hráč A stiskne **J** a přemění se do vlka:
   - *Očekávaný výsledek*:
     - Hráč B na svém monitoru okamžitě vidí, jak se postava Hráče A proměnila ve čtyřnohého vlka.
     - Vidí správnou animaci běhu a otáčení hlavy Hráče A.
     - Hráč B se zapnutým F3 + B vidí, že i z pohledu serveru a ostatních klientů má Hráč A zmenšený hitbox (0.6 x 0.85).
3. Hráč A stiskne **J** a vrátí se do člověka:
   - Hráč B vidí okamžitý návrat lidského modelu hráče a standardní výšku postavy.
