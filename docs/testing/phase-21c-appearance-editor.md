# Phase 21C.1 — Ruční checklist: Editor vzhledu hráčského vlkodlaka

Tento dokument slouží k ručnímu ověření v grafickém klientu a multiplayeru pro úkol **21C.1** (`WerewolfAppearanceScreen`, `PlayerWerewolfAppearance`, `WolfFormRenderer`, `DireFormRenderer`).

---

## 1. Otevření editoru a oprávnění
- [ ] **Lidská forma (vlkodlak)**: Otevřít Codex Lycanis → záložka *Příběh & Questy* → tlačítko **Vzhled** otevře editor bez přeměny postavy.
- [ ] **Wolf forma**: Otevřít editor přes Codex nebo přemapovaný keybind (`key.nocturna.appearance_editor`, standardně nepřiřazený).
- [ ] **Dire forma**: Otevřít editor v Dire formě; editor se otevře s výchozím náhledem Dire formy.
- [ ] **Jiný archetyp / bez archetypu**: Tlačítko v Codexu není zobrazeno; stisknutí keybindu zobrazí hlášku `message.nocturna.not_werewolf` a editor se neotevře.
- [ ] **Keybind**: V *Ovládání / Key Binds* lze klávesu `Otevřít editor vzhledu vlkodlaka` přiřadit a přemapovat; ve výchozím stavu je nepřiřazená.

## 2. 3D náhled a ovládání v editoru
- [ ] **Skutečné 3D modely**: Vlevo se vykresluje skutečný 3D model Wolf a Dire (nikoli Steve ani statický obrázek).
- [ ] **Přepínač Wolf / Dire**: Přepnutí mezi Wolf a Dire formou plynule přepne náhled a nijak nezmění aktuální formu hráče ve světě ani neuloží profil.
- [ ] **Otáčení myší**: Tažení levým tlačítkem myši uvnitř náhledového okna plynule otáčí model kolem osy Y (a jemně naklání v ose X).
- [ ] **Všechny volby**:
  - [ ] Srst (`default`, `ashen`, `black`, `chestnut`, `pale`, `woods`)
  - [ ] Odstín srsti (`neutral` + 8 přirozených odstínů)
  - [ ] Vzor (`none`, `underbelly`, `dorsal_stripe`, `socks`, `brindle`, `dappled`, `mask`)
  - [ ] Odstín vzoru (`neutral` + 9 přirozených odstínů, nezávislý na odstínu srsti)
  - [ ] Oči (`yellow`, `blue`, `green`, `red`, `orange`, `violet`, `white`) — čistě emissive bez tintu srsti či vzoru.
- [ ] **Náhodně**: Tlačítko *Náhodně* mění pouze lokální náhled a vždy vybere platnou kombinaci.
- [ ] **Zrušit / Escape**: Změny v náhledu se po stisku *Zrušit* nebo `Esc` zahodí; hráč ve světě si zachová původní potvrzený vzhled.

## 3. Uložení a potvrzení serverem
- [ ] **Čekání na potvrzení**: Po kliknutí na *Uložit* se tlačítko deaktivuje a zobrazí stav `Ukládám...` před potvrzením.
- [ ] **Potvrzení serverem**: Po přijetí `SaveWerewolfAppearanceResultPayload(true)` se zobrazí `Vzhled uložen` a změna se okamžitě projeví na hráči bez relogu.
- [ ] **Zamítnutí**: Při zamítnutí (např. spam klikání / rate limit nebo neplatný požadavek) se zobrazí chybová hláška a editor ponechá rozpracovaný návrh pro úpravu nebo zrušení.
- [ ] **Žádný zásah do gameplaye**: Uložení vzhledu nezmění transformaci, schopnosti, statistiky, hitbox, velikost ani progres hráče.

## 4. Multiplayerová synchronizace a persistence
- [ ] **Viditelnost druhým hráčem**: Druhý připojený hráč vidí změnu vzhledu ve Wolf i Dire formě okamžitě po uložení bez relogu.
- [ ] **Pozdní připojení a začátek trackování**: Hráč B se připojí později nebo přijde do trackovací vzdálenosti hráče A → vidí správný uložený vzhled hráče A.
- [ ] **Smrt a respawn**: Po smrti a respawnu si hráč zachová uložený vzhled v obou formách.
- [ ] **Relog, změna dimenze a restart**: Po odpojení/připojení, průchodu do Netheru/Endu a restartu serveru/klienta zůstává uložený vzhled zachován (žádný reset podle nového `entityId`).

## 5. Izolace od světa a NPC
- [ ] **NPC (`WildWerewolfEntity`)**: Divocí vlkodlaci nadále používají biome varianty a deterministické tinty; úprava vzhledu hráče je neovlivní.
- [ ] **Izolace animací**: Náhled v editoru zůstává v klidovém/idle stavu bez hurt/death/attack/howl/aware stavu ze světa a neovlivňuje animace hráče ani okolních NPC.
- [ ] **Hurt / Death ve světě**: Zásah a smrt hráče ve Wolf i Dire formě zachovává červený hurt overlay na srsti a vzoru, zatímco emissive oči zůstávají bez červeného overlaye.

## 6. Responzivita GUI
- [ ] **GUI Scale & malé rozlišení**: Ověřit při malém okně (např. `854×480`, GUI scale 2) i větším GUI scale (3–4), že žádné tlačítko, text ani 3D náhled nepřesahují mimo obrazovku.
