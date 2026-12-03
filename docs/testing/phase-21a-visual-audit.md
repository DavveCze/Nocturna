# Phase 21A — Vizuální audit vlkodlačí části

Tento dokument shrnuje cílenou inventuru vizuální cesty, assetů, animací a rendererů pro vlkodlačí část módu **Nocturna** (MC `26.1.2`, NeoForge `26.1.2.130`, GeckoLib `5.5.3`).

---

## 1. Přehled forem a entit

### 1.1 Hráč — Human Form (`nocturna:human`)
- **Použitý renderer / model**: Vanilla `PlayerRenderer` / `AvatarRenderer` (`RenderPlayerEvent.Pre` není zrušen).
- **Resource ID geometrie**: Vanilla player/avatar model (Steve/Alex).
- **Resource ID textury**: Vanilla skin hráče.
- **Resource ID animací**: Vanilla player animace.
- **Skutečně používané animation names**: Vanilla.
- **Stav**: Staticky bez nalezené závady.
- **Nutné ověřit v klientu**: Návrat z Wolf/Dire formy do Human formy obnoví vanilla model, výšku hitboxu (`0.6 × 1.8`, eye `1.62`) a zobrazení brnění/itemů.

### 1.2 Hráč — Wolf Form (`nocturna:werewolf/wolf_form`)
- **Použitý renderer / model**: `WolfFormRenderer` (`AdultWolfModel` přes `ModelLayers.WOLF`, zbroj přes `ModelLayers.WOLF_ARMOR`).
- **Resource ID geometrie**: Vanilla `ModelLayers.WOLF` a `ModelLayers.WOLF_ARMOR`.
- **Resource ID textury**:
  - Srst (`FUR_TEXTURES`, 6 variant): `nocturna:textures/entity/werewolf/wolf_form.png`, `_ashen`, `_black`, `_chestnut`, `_pale`, `_woods`.
  - Vzor (`PATTERN_TEXTURES`, `null` + 6 variant): `wolf_form_pattern_{underbelly,dorsal_stripe,socks,brindle,dappled,mask}.png` (`RenderTypes.entityTranslucent`).
  - Oči (`EYE_TEXTURES`, 7 variant): `wolf_form_eyes_{yellow,blue,green,red,orange,violet,white}.png` (`RenderTypes.eyes`).
  - Wolf Armor: vanilla `textures/entity/equipment/wolf_body/armadillo_scute.png`, `_overlay.png`, `textures/entity/wolf/wolf_armor_crackiness_{low,medium,high}.png`.
- **Resource ID animací**: Vanilla `AdultWolfModel.setupAnim(WolfRenderState)`.
- **Skutečně používané animation names**: Vanilla wolf animace (chůze, běh, sed/plížení, rotace hlavy).
- **Potvrzená závada (původní stav → opraveno v 21A)**:
  1. **Původní stav**: `WolfFormRenderer.renderWolfArmor` při prázdném `state.chestEquipment` přebíral `Minecraft.getInstance().player.getItemBySlot(CHEST)` — v multiplayeru tak mohl cizí hráč ve vlčí formě zobrazit Wolf Armor lokálního hráče.
     **Opravený stav**: Fallback odstraněn; `renderWolfArmor` čte výhradně `state.chestEquipment`.
- **Nutné ověřit v klientu**: Vlastní Wolf Form ve 3. osobě, item v tlamě, Wolf Armor, jiný hráč ve Wolf Form (bez přebírání zbroje lokálního hráče).

### 1.3 Hráč — Dire Form (`nocturna:werewolf/dire_form`)
- **Použitý renderer / model**: `DireFormRenderer` (`GeoObjectRenderer<DireFormAnimatable, AvatarRenderState, GeoRenderState.Impl>`) + `DireFormModel` + `DireFormAnimatable`.
- **Resource ID geometrie**: `nocturna:werewolf_beast` → `assets/nocturna/geckolib/models/werewolf_beast.geo.json`.
- **Resource ID textury**:
  - Srst (`FUR_VARIANTS`, 6 variant): `nocturna:textures/entity/werewolf/werewolf_beast.png`, `_ashen`, `_black`, `_chestnut`, `_pale`, `_woods`.
  - Vzor (`PATTERN_VARIANTS`, `null` + 6 variant): `werewolf_beast_pattern_{underbelly,dorsal_stripe,socks,brindle,dappled,mask}.png`.
  - Oči (`EYE_VARIANTS`, 7 variant): `werewolf_beast_eyes_{yellow,blue,green,red,orange,violet,white}.png`.
- **Resource ID animací**: `nocturna:werewolf_beast` → `assets/nocturna/geckolib/animations/werewolf_beast.animation.json`.
- **Skutečně používané animation names** (`DireFormAnimatable`):
  - Controller `movement` (transitionTicks=5, `EASE_OUT_QUAD`):
    - `animation.werewolf_beast.idle` (loop)
    - `animation.werewolf_beast.walk` (loop)
    - `animation.werewolf_beast.run` (loop)
    - `animation.werewolf_beast.sneak` (loop)
    - `animation.werewolf_beast.sneak_walk` (loop)
    - `animation.werewolf_beast.aware` (one-shot, `animation_length: 2.4` s = 48 ticků)
  - Controller `howl` (transitionTicks=8, `EASE_IN_OUT_SINE`):
    - `animation.werewolf_beast.howl` (one-shot, `animation_length: 2.0` s = 40 ticků)
  - Controller `attack` (transitionTicks=5):
    - `animation.werewolf_beast.attack_paw` (one-shot, `0.5` s)
    - `animation.werewolf_beast.attack_bite` (one-shot, `0.5` s)
- **Potvrzené závady (původní stav → opraveno v 21A)**:
  1. **Původní stav**: `DireFormRenderer` používal `RenderTypes::eyes` (emissive/additive) i pro vrstvu `PATTERN_TEXTURE`, takže vzory srsti ve tmě svítily jako oči.
     **Opravený stav**: `PATTERN_TEXTURE` používá `RenderTypes::entityTranslucent`, zatímco `EYES_TEXTURE` zůstává na `RenderTypes::eyes`.
  2. **Původní stav**: `ClientForgeEvents.onClientTick` spouštěl `DireFormRenderer.triggerAware(..., 120)` (6,0 s), ale aktivní `animation.werewolf_beast.aware` v `geckolib/animations/werewolf_beast.animation.json` má délku `2.4` s (48 ticků) a `loop: false` — model tak po dohrání animace zamrzal na posledním snímku na dalších 3,6 s.
     **Opravený stav**: `triggerAware` upraveno na `48` ticků (`2.4 s`).
  3. **Původní stav**: `HowlAnimationPayload.handle` přímo odkazoval na klientskou třídu `DireFormRenderer` bez dist guardu (riziko při verifikaci/načtení na dedikovaném serveru).
     **Opravený stav**: Doplněn `FMLEnvironment.getDist() == Dist.CLIENT` guard + vnořený `ClientHandler`.
  4. **Původní stav**: Při opuštění Dire Form se na klientu nečistil aktivní howl/aware stav dané entity.
     **Opravený stav**: Při přechodu pryč z `FORM_WEREWOLF_DIRE` se volá `DireFormRenderer.clearEntityState(...)`.
- **Nutné ověřit v klientu**: Idle, chůze, sprint, plížení, attack paw/bite, aware, howl při pohledu na noční oblohu, rotace hlavy, zobrazení cizího hráče v Dire Form.

### 1.4 `WildWerewolfEntity` (`nocturna:wild_werewolf`)
- **Použitý renderer / model**: `WildWerewolfRenderer` (`MobRenderer` s `VillagerModel` v `HUMAN` stavu; delegace na `DireFormRenderer` v `DIRE` stavu).
- **Resource ID geometrie**: `ModelLayers.VILLAGER` (human) / `nocturna:werewolf_beast` (dire).
- **Resource ID textury**: `minecraft:textures/entity/villager/villager.png` (human) / `werewolf_beast*.png` (dire).
- **Resource ID animací**: Vanilla `VillagerModel` (human) / `nocturna:werewolf_beast` (dire).
- **Skutečně používané animation names**: Stejné jako hráčská Dire Form (podle `AvatarRenderState` přeneseného ve `WildWerewolfRenderer.submit`).
- **Potvrzené závady (původní stav → opraveno v 21A / backlog)**:
  1. **Původní stav**: `WildWerewolfRenderer` extrahoval `state.variant` (`WerewolfVariant`: `PALE`, `WOODS`, `ASHEN`, `BLACK`, `CHESTNUT`, `RUSTY`, `SNOWY`), ale při volání `DireFormRenderer.render(...)` ji nepředával — srst NPC byla ignorována a vybírala se podle `entityId`.
     **Opravený stav**: `WildWerewolfRenderer` předává `DireFormRenderer.furTextureForVariant(state.variant)` i `state.ageInTicks`.
  2. **Otevřené (backlog)**: Pro varianty `RUSTY` a `SNOWY` neexistují dedikované textury `werewolf_beast_rusty.png` a `werewolf_beast_snowy.png` (dočasně mapováno na `chestnut` a `pale`).
  3. **Opraveno v 21B (staticky a unit testy ověřeno, čeká na kontrolu v klientu)**:
     - `WildWerewolfRenderer.submit` nově předává `state.hasRedOverlay` a `state.deathTime` (extrahované vanilla `LivingEntityRenderer.extractRenderState`) do `AvatarRenderState`.
     - `DireFormRenderer.getPackedOverlay` vrací standardní `OverlayTexture` souřadnice pro `state.hasRedOverlay`; vrstva očí (`EYES_TEXTURE`) si dočasně nastavuje `OverlayTexture.NO_OVERLAY`, aby oči zůstaly bez červeného hurt přebarvení.
     - `DireFormRenderer.render` aplikuje vanilla-like položení na bok (`Axis.ZP.rotationDegrees(deathRotationDegrees(state.deathTime))`, 0°→90°, ošetřené proti `NaN`), bez zdvojení s `LivingEntityRenderer` a v lidské formě zcela vynechané.
     - `DireFormRenderer.addRenderData` nastavuje per-entity `IS_DEAD` (`deathTime > 0`) a potlačuje `IS_MOVING`, `SPRINTING`, `IS_CROUCHING`, `SWINGING_ARM`, `IS_HOWLING`, `IS_AWARE` i natáčení hlavy v `adjustModelBonesForRender`; `DireFormAnimatable` při `IS_DEAD` vrací `PlayState.STOP` na všech 3 controllerech.
     - **Ověření GeckoLib 5.5.3 (`PlayState.STOP`) ze zdrojových kódů**: `AnimationController.checkControllerState` při přechodu na `PlayState.STOP` nastaví `timelineTime = timeline.lastAnimationEndTime()` a spustí závěrečnou resetovací přechodovou fázi (`transitionTicks` 5/8/5), ve které `AnimationProcessor.findResetPointValue` interpoluje kosti zpět do `transform.defaultValue` (neutrální póza); po dokončení nastaví `timelineTime = FINISHED_ANIMATING`, `isAnimatingBones()` vrací `false` a per-entity `AnimatableManager` neaplikuje žádné animační přepisy. Vizuální chování přechodu v živém klientu zatím nelze potvrdit bez spuštění klienta.
     - **Opraveno v 21B.1 (staticky a unit testy ověřeno)**: `WildWerewolfEntity.tick()` nadále volá `super.tick()`, ale na serveru při `!isAlive() || isDeadOrDying()` nevyhodnocuje automatické přepínání Human/Dire (`WildWerewolfRules.resolveTickDireForm`), takže umírající `WildWerewolfEntity` zachová poslední formu až do standardního odstranění entity se zachováním lootu, XP, questů, délky smrti, tintů, očí, overlaye i death rotace.
- **Nutné ověřit v klientu**:
  - Denní vesničan vs. noční/stříbrem vyprovokovaná Dire Form, jednotlivé varianty (`PALE`, `WOODS`, `ASHEN`, `BLACK`, `CHESTNUT`, `RUSTY`, `SNOWY`), vizuální škálování podle úrovně (`0.94`–`1.10`).
  - Ruční vizuální checklist 21B:
    1. Zásah živého Dire NPC ve dne i ve tmě (krátký červený hurt overlay).
    2. Po probliknutí návrat původní srsti a vzoru (`furTint` / `patternTint`).
    3. Čistá barva svítících očí bez červeného overlaye ani zděděných tintů.
    4. Smrt stojícího i pohybujícího se Dire NPC (plynulé položení na bok o 90°).
    5. Smrt během útoku (okamžité zastavení útočné/pohybové animace).
    6. Živé NPC vedle umírajícího NPC (živé dál normálně animuje).
    7. Hráč v Dire formě vedle umírajícího NPC (žádný únik stavu).
    8. Smrt NPC s různým `visualScale` (úhel 90° zachován, bez nepřiměřeného propadu pod zem).
    9. Lidská forma NPC — standardní vanilla hurt/death bez dvojité rotace.
    10. Zachování normálního lootu a odstranění entity.

---

## 2. Klasifikace assetů (`assets/nocturna/...`)

### A. Aktivně používané assety
- `geckolib/models/werewolf_beast.geo.json` (GeckoLib 5 model pro Dire Form)
- `geckolib/animations/werewolf_beast.animation.json` (GeckoLib 5 animace pro Dire Form; všech 9 animací ověřeno testem `GeckoLibGsonLoader`)
- `textures/entity/werewolf/werewolf_beast*.png` (6× srst, 6× pattern, 7× oči — všechny 128×128 px)
- `textures/entity/werewolf/wolf_form*.png` (6× srst, 6× pattern, 7× oči — všechny 64×32 px)
- `sounds/entity/werewolf/dire_howl.ogg` + `sounds.json` (`entity.werewolf.dire_howl`)

### B. Zjevně neplatné odkazy
- Žádné rozbité nebo neexistující `Identifier` cesty nebyly nalezeny (všechny odkazované textury, modely, animace a zvuky fyzicky existují).

### C. Historické / nyní neodkazované assety (ponechat bez mazání)
- `geo/werewolf_beast.geo.json` (starší GeckoLib 4 cesta; obsahově shodná s `geckolib/models/werewolf_beast.geo.json`)
- `animations/werewolf_beast.animation.json` (starší GeckoLib 4 cesta s odlišnými délkami animací, např. `aware` 6 s)
- `sounds/entity/werewolf/dire_step1.ogg` .. `dire_step5.ogg` (kroky Dire Form záměrně používají vanilla `SoundEvents.WOLF_STEP` s `pitch=0.75F` v `ClientForgeEvents.onPlaySound`, viz `DireFormTransformationTest`)
- `subtitles.nocturna.entity.werewolf.dire_step` v `cs_cz.json` / `en_us.json` (historický klíč pro `dire_step`)

### D. Nejasné použití / Backlog
- Chybějící textury pro `WerewolfVariant.RUSTY` (`werewolf_beast_rusty.png`, `wolf_form_rusty.png`) a `WerewolfVariant.SNOWY` (`werewolf_beast_snowy.png`, `wolf_form_snowy.png`) — dočasně mapováno na `chestnut` a `pale`.
- Chybějící dedikovaná animace smrti (`animation.werewolf_beast.death`) v `werewolf_beast.animation.json`.
- `WildWerewolfEntity` v Dire Form aktuálně nemá vlastní `isSprinting()` / sprint animaci ani `aware`/`howl` trigger na NPC straně.
