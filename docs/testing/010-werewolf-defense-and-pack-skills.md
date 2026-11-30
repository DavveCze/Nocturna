# Manuální test 010: Defense, Core, Pack (Line A) & Přepínání schopností

1. **Přepínání schopností (`V` / `R`)**:
   - Odemkni `BESTIAL_RAGE` a `HYPER_ARMOR`.
   - Stiskni `V` -> na action baru se zobrazí vybraná schopnost a stav (`Připraveno` / zbývající cooldown).
   - Stiskni `R` -> aktivuje se aktuálně vybraná schopnost.
2. **Poison & Wither redukce**:
   - S `POISON_REDUCTION_1` je poškození jedem poloviční; s `POISON_REDUCTION_2` se jed okamžitě odstraní a nezpůsobuje poškození.
   - S `WITHER_REDUCTION` je poškození efektem Wither sníženo o 60 %.
3. **Survival Instinct & Hyper Armor**:
   - Při poklesu HP pod 15 % se spustí `SURVIVAL_INSTINCT` (-30 % damage na 8 s, +15 % speed na 5 s, cooldown 60 s).
   - `HYPER_ARMOR` poskytuje -50 % damage (-25 % proti stříbru) a +1.0 `KNOCKBACK_RESISTANCE` na 10 s.
4. **Night Prowler & Unpleasant Presence**:
   - `NIGHT_PROWLER` v noci nebo v proměněné formě obnovuje `NIGHT_VISION`.
   - `UNPLEASANT_PRESENCE` v proměněné formě odhání pasivní zvířata v okruhu 8 bloků.
5. **Pack Line A (`PACK_SPIRIT`, `BORN_LEADER`, `WOLF_MASTER`, `ALPHA_STRIKE`)**:
   - `WOLF_MASTER`: pravé kliknutí kostí na divokého vlka ho 100 % ochočí; prázdnou rukou v proměněné formě 40 % šance.
   - `BORN_LEADER`: ochočení vlci v okruhu 20 bloků získají +3.0 `ATTACK_DAMAGE` a +6.0 `ARMOR`.
   - `ALPHA_STRIKE`: přivolá max 6 ochočených vlků v kruhu kolem hráče, zaměří je na posledního soupeře a posílí je na 10 s.
