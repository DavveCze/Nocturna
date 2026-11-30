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
- **Hunter Camp**: Lehká jigsaw struktura (`nocturna:hunter_camp`) v biomech `plains`, `forest`, `taiga` se stříbrným lootem (`nocturna:chests/hunter_camp`) a spawnem 3 `HunterEntity` + 1 `CampLeaderEntity`.
- **Questy**: Dopojeny `there_is_no_safe_place`, `ive_gained_more_power` (5× `HunterEntity`), `who_are_they` (1× `MasterHunterEntity`), `find_and_kill`, `war_is_near` (3× `CampLeaderEntity`) a rozšířen `harbinger_of_the_death`.
