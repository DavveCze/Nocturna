# Testovací scénář 001: Ověření nezávislosti a integrity per-player dat

Tento dokument slouží jako návod pro ruční verifikaci prvního funkčního řezu módu **Nocturna** (Minecraft 26.1.2, NeoForge) v prostředí dvou hráčů (LAN nebo dedikovaný server).

---

## 1. Příprava testovacího prostředí
1. Spusťte testovací Minecraft server nebo LAN svět se dvěma připojenými hráči:
   - **Hráč A** (např. `PlayerA`) – administrátor / operátor (vyžaduje op úroveň 2).
   - **Hráč B** (např. `PlayerB`) – běžný hráč bez op.
2. Zkontrolujte výchozí stav obou hráčů příkazem:
   ```mcfunction
   /nocturna info PlayerA
   /nocturna info PlayerB
   ```
   *Očekávaný výsledek*:
   - Obou hráčů je `archetype: none`, `form: nocturna:human`, `level: 1 (XP: 0)`, `SP: 0`.

---

## 2. Testovací scénáře

### Scénář A: Nezávislost dat dvou hráčů (Multiplayer Isolation)
1. Operátor nastaví Hráče A jako vlkodlaka a přidá mu zkušenosti:
   ```mcfunction
   /nocturna set PlayerA werewolf
   /nocturna xp PlayerA add 450
   ```
2. Zkontrolujte stav obou hráčů:
   ```mcfunction
   /nocturna info PlayerA
   /nocturna info PlayerB
   ```
   *Očekávaný výsledek*:
   - **Hráč A**: Archetyp `nocturna:werewolf`, Úroveň `3`, XP `450`, SP `2`, odemčena schopnost `nocturna:werewolf/wolf_form`.
   - **Hráč B**: Archetyp zůstává `none`, Úroveň `1`, XP `0`, SP `0`. Data Hráče B nejsou nijak ovlivněna.
3. Hráč A se přemění do vlčí formy:
   ```mcfunction
   /nocturna form PlayerA wolf
   ```
   *Očekávaný výsledek*:
   - Hráč A získá +10 HP (5 srdíček navíc) a +15 % rychlost pohybu.
   - Hráč B má standardních 20 HP a běžnou vanilkovou rychlost chůze.
4. Hráč A se odpojí ze serveru (`Disconnect`).
5. Hráč B zkontroluje své zdraví a atributy, popř. provede interakci se světem (běh, skok).
   *Očekávaný výsledek*:
   - Hráč B zůstává zcela beze změny. Odpojení Hráče A nijak nezasahuje do stavu ani paměti Hráče B.

---

### Scénář B: Persistence při odpojení a znovupřipojení (Disconnect & Reconnect)
1. Hráč A je stále vlkodlakem s levelem 3 a 450 XP, v aktivní formě `nocturna:werewolf/wolf_form`.
2. Hráč A se znovu připojí na server (`Reconnect`).
3. Zkontrolujte data a atributy po přihlášení:
   ```mcfunction
   /nocturna info PlayerA
   ```
   *Očekávaný výsledek*:
   - Data se načetla z NBT přes Data Attachmenty.
   - Archetyp je stále `nocturna:werewolf`.
   - Úroveň je stále `3`, XP `450`, SP `2`.
   - **Kritická kontrola**: XP ani body se neresetovaly na 0 (oprava dřívější chyby v legacy kódu, kde login volal nulovací `initPlayer(false)`).
   - Aktivní forma zůstala `nocturna:werewolf/wolf_form`, bonusové zdraví (+10 HP) i rychlost (+15 %) jsou stále aktivní.

---

### Scénář C: Smrt a respawn (Death & Respawn Lifecycle)
1. Hráč A je ve formě vlka (`nocturna:werewolf/wolf_form`) s plnými bonusovými srdíčky.
2. Hráč A zemře (např. příkazem `/kill PlayerA` nebo pádem z výšky).
3. Hráč A klikne na tlačítko `Respawn`.
4. Ověřte stav po znovuzrození:
   ```mcfunction
   /nocturna info PlayerA
   ```
   *Očekávaný výsledek*:
   - **Forma se resetovala**: Hráč A se znovuzrodil v lidské podobě (`nocturna:human`).
   - **Čisté atributy**: Hráč A má přesně standardních 20 HP (10 plných srdíček). Žádné přebývající ani duplikované modifikátory zdraví či rychlosti nezůstaly viset.
   - **Zachovaný progres**: Archetyp je stále `nocturna:werewolf`, úroveň je `3`, XP `450`, body `2` a odemčené schopnosti zůstaly zachovány (díky NeoForge `copyOnDeath()`).
5. Hráč A se může znovu kdykoliv přeměnit do vlka:
   ```mcfunction
   /nocturna form PlayerA wolf
   ```
   - Forma se úspěšně aktivuje a bonusové atributy se znovu čistě přičtou.

---

### Scénář D: Klientská synchronizace v dosahu (Network Sync & Tracking)
1. Hráč B stojí vedle Hráče A (tak, aby byl Hráč A v zorném poli / tracking dosahu Hráče B).
2. Hráč A provede přeměnu z člověka na vlka:
   ```mcfunction
   /nocturna form PlayerA wolf
   ```
3. Sledujte chování u Hráče B:
   - Server automaticky odešle paket `SyncAttachmentsPayload` (attachment `nocturna:player_transformation`) všem trackujícím klientům.
   - Na klientovi Hráče B má entita Hráče A nastaven `activeFormId = nocturna:werewolf/wolf_form`.
4. Hráč A provede návrat do lidské podoby:
   ```mcfunction
   /nocturna form PlayerA human
   ```
   - Klient Hráče B obdrží synchronizovaný stav `nocturna:human`.
5. **Soukromí dat**:
   - Attachment `nocturna:player_progression` (level, body, XP) je nakonfigurován s predikátem `(holder, to) -> holder == to`. Klient Hráče B tedy tato data o Hráči A nikdy po síti neobdrží.
