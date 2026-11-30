# ADR 011: Werewolf Support Line B Utility Skills (`BESTIAL_INSTINCTS`, `BURY`, `TRACKING`)

## Kontext
Dokončení posledních 3 zbývajících skillů vlkodlačího stromu (Support Branch — Line B), čímž jsou implementovány všechny skilly v `WerewolfSkills.java`.

## Rozhodnutí
1. **`BESTIAL_INSTINCTS`**: Pasivní pohybové bonusy v proměněné formě (`Wolf_form` / `Dire_form`) řešeny čistě přes `AttributeModifier` (`STEP_HEIGHT` `+0.5`, `JUMP_STRENGTH` `+0.12` `ADD_MULTIPLIED_TOTAL`, `SAFE_FALL_DISTANCE` `+3.0`), uklízené v `HUMAN`. V serverovém ticku (každých 40 ticků) odhání `AbstractSkeleton` v okruhu 10 bloků.
2. **`BURY`**: Aktivní schopnost (cooldown 15 s / 300 ticků) zapojená do `R` / `V` přepínače. Vytváří blok `nocturna:buried_stash` (`BuriedStashBlock` + `BuriedStashBlockEntity`, 9-slotový `ChestMenu.oneRow`) na povolených přírodních blocích bez existující `BlockEntity`.
3. **`TRACKING`**: Aktivní schopnost (cooldown 20 s / 400 ticků) zapojená do `R` / `V` přepínače. Dosah `48 + 6 * level`, prioritně sleduje posledního soupeře nebo hráče, jinak až 5 nejbližších `LivingEntity`, aplikuje `MobEffects.GLOWING` na 10 s a vypisuje vzdálenost + 8směrný kompas na action bar.
