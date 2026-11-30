# 013 — Hunters NPCs, Mercenary Hiring, Hunter Camp & Questline Completion

## Rozhodnutí
- **Balíček `cz.wolfyr.nocturna.hunters`**: Všechny entity lovců (`HunterEntity`, `MasterHunterEntity`, `CampLeaderEntity`) a čistá pravidla (`HunterBehaviorRules`) jsou odděleny do vlastního balíčku jako entitní základ pro budoucí hratelný archetyp Lovce.
- **Pravidla agrese (`HunterBehaviorRules.shouldAttackPlayer`)**:
  - Útok hráče na lovce vždy spustí nepřátelství.
  - Nevlkodlaci (a najatí zaměstnavatelé) nejsou cílem.
  - Proměněný vlkodlak (`Wolf_form` / `Dire_form`) je vždy cílem.
  - Vlkodlak v `HUMAN` formě s aktivní pasivkou `CAMOUFLAGE` není lovci napaden.
  - Jinak lovci útočí na vlkodlaky s `EVIL` karmou.
- **Najímání žoldáků**: Běžný `HunterEntity` lze najmout za 5 smaragdů (`Items.EMERALD`). `ownerUuid` a režim `followingOwner` se ukládají perzistentně přes `ValueOutput`/`ValueInput`.
- **Vizuál Lovců (`HunterRenderer` + `finalizeSpawn`)**: `HunterRenderer` používá `HumanoidArmorLayer` (`ModelLayers.PLAYER_ARMOR`), takže se lovcům reálně renderuje vybavené brnění. Při spawnu dostávají tematické brnění a stříbrnou zbraň s nízkou šancí na drop (`0.05F` brnění, `0.08F–0.10F` zbraň). Všechny 3 64×64 skin textury (`hunter.png`, `master_hunter.png`, `camp_leader.png`) mají detailní obličej a stínovaný oděv.
- **Dvouúrovňové struktury Lovců**:
  - `nocturna:hunter_camp` (`camp_main.nbt`, `terrain_adaptation: "beard_thin"`): Malý hlídkový kemp (~11×11) na povrchu s táborákem, stanem, palisádou, truhlou s lootem a spawnem **1× `MasterHunterEntity` + 2× `HunterEntity`**.
  - `nocturna:hunter_village` (`village_main.nbt`, `terrain_adaptation: "beard_box"`): Velká opevněná vesnice (~32×32) v biomech `plains`, `forest`, `taiga` s palisádou, vstupní branou, 4 rohovými strážními věžemi, centrálním náměstím, kovárnou, kasárnami a hlavní síní velitele (`Leader's Hall`). Spawn: **14× `HunterEntity`, 4× `MasterHunterEntity`, 1× `CampLeaderEntity`**.
- **Questy**: Dopojeny `there_is_no_safe_place`, `ive_gained_more_power` (5× `HunterEntity`), `who_are_they` (1× `MasterHunterEntity`), `find_and_kill` (objevení `nocturna:hunter_village` nebo přiblížení k `CampLeaderEntity`), `war_is_near` (3× `CampLeaderEntity`) a rozšířen `harbinger_of_the_death`.
