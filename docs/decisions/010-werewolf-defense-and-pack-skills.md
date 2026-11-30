# ADR 010: Werewolf Defense, Core, Pack Skills & Active Ability Cycling

## Kontext
Doplnění zbývajících efektů větví Defense, Core a Support (Pack Line A) z `WerewolfSkills.java` a zavedení systému přepínání aktivních schopností (1 aktivační klávesa `R` + 1 přepínací klávesa `V`).

## Rozhodnutí
1. **Žádné vanilkové bojové potion efekty**: Všechny bojové buffy a redukce poškození jsou řešeny výhradně přes transient `AttributeModifier` a `LivingIncomingDamageEvent` s per-player timery v `PlayerProgression`. Jediná výjimka je `MobEffects.NIGHT_VISION` pro `NIGHT_PROWLER`.
2. **Přepínání aktivních schopností**: `PlayerProgression` je zpětně kompatibilně rozšířen o `Optional<Identifier> selectedActiveAbility`. Klávesa `V` posílá `CycleActiveAbilityPayload` a cykluje mezi odemčenými aktivními schopnostmi (`BESTIAL_RAGE`, `HYPER_ARMOR`, `ALPHA_STRIKE` mimo formy). Klávesa `R` aktivuje vybranou schopnost (nebo automaticky první odemčenou).
3. **Nesčítání obranných redukcí**: `HYPER_ARMOR` (-50 % normal, -25 % silver) a `SURVIVAL_INSTINCT` (-30 %) se nesčítají; aplikuje se vždy jen silnější z aktivních redukcí.
4. **Smečka (Pack Line A)**: `PACK_SPIRIT` (max 4 stacky po +4 % `ATTACK_DAMAGE` a `MOVEMENT_SPEED`), `BORN_LEADER` (+3 `ATTACK_DAMAGE` a +6 `ARMOR` vlkům v okruhu 20 bloků), `WOLF_MASTER` (okamžité ochočení kostí / 40 % prázdnou rukou v proměněné formě) a `ALPHA_STRIKE` (přivolání max 6 vlků, `setTarget`, +30 % `ATTACK_DAMAGE` a +25 % `MOVEMENT_SPEED` na 10 s).
