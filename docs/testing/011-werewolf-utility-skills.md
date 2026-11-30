# Manuální test 011: Support Line B (`BESTIAL_INSTINCTS`, `BURY`, `TRACKING`)

1. **`BESTIAL_INSTINCTS`**:
   - V proměněné formě (`Wolf_form` / `Dire_form`) plynule vyběhneš celý 1 blok (`STEP_HEIGHT`), skáčeš výš a přežiješ vyšší pád.
   - Kostlivci (`AbstractSkeleton`) v okruhu 10 bloků jsou odháněni.
   - V lidské formě (`HUMAN`) jsou modifikátory čistě odstraněny.
2. **`BURY`**:
   - Přepni na `BURY` klávesou `V` a aktivuj klávesou `R` při pohledu na hlínu/trávu/písek/štěrk.
   - Blok se změní na `nocturna:buried_stash`, pravým kliknutím otevřeš 9-slotovou skrýš, při rozbití vypadnou uložené itemy.
   - Při pokusu o zahrabání do kamene se cooldown nespotřebuje.
3. **`TRACKING`**:
   - Přepni na `TRACKING` klávesou `V` a aktivuj klávesou `R`.
   - Cíle v dosahu (`48 + 6 * level`) získají `GLOWING` na 10 s a na action baru se zobrazí vzdálenost a směr.
