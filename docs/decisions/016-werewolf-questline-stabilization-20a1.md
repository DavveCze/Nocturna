# 016 — Stabilizace 20A.1: milníky první transformace a migrace starých werewolf stavů

## Kontext
V balíku 20A mohlo dojít k softlocku, pokud hráč prodělal první transformaci na vlkodlaka (kousnutím nebo elixírem) dříve, než vyrobil `Codex Lycanis` (`CRAFTED_CODEX`). Protože `BITE_TRANSFORM` a `VOLUNTARY_TRANSFORM` vyžadovaly `CRAFTED_CODEX`, první transformace se v `PlayerQuests` neuložila a `nocturna_wolf_gift_origin` byl odstraněn.

## Rozhodnutí
1. **Oddělení původu infekce od milníku první transformace**:
   - `nocturna_wolf_gift_origin` v `persistentData` uchovává pouze dočasný původ aktivní infekce (`bite` / `elixir`). Samotná infekce nespustí splnění questu.
   - Po úspěšném přežití první transformace se do `PlayerQuests` zapíše persistentní pole `first_transformation_origin` (`TransformationOrigin`: `bite`, `elixir`, nebo `legacy_recovery`).
   - Při následné výrobě `Codex Lycanis` (a při přihlášení) se dosažený milník idempotentně vyhodnotí: pokud odpovídající quest (`BITE_TRANSFORM` / `VOLUNTARY_TRANSFORM`) ještě není splněn a jeho choice group není uzavřena, dokončí se právě jednou s vyplacením odměny pouze jednou.

2. **Bezpečná migrace existujících werewolf hráčů bez historického původu**:
   - Při přihlášení (`PlayerLoggedInEvent`) metoda `QuestService.migrateLegacyWerewolfState` zkontroluje hráče s archetypem `nocturna:werewolf`.
   - Pokud hráč nemá nastaveno `first_transformation_origin` a nemá splněný ani `bite_transform`, ani `voluntary_transform`, **nehádá se** `bite` ani `elixir`.
   - Místo toho se nastaví neutrální milník `first_transformation_origin = "legacy_recovery"`.
   - `LEGACY_RECOVERY`:
     - Uzavře původní alternativy (`bite_transform`, `voluntary_transform`) v `CHOICE_TRANSFORMATION_ORIGIN`, takže se ani jedna nemůže dokončit a nevznikají dvojité odměny.
     - Jakmile má hráč splněno `crafted_codex`, odemkne přímo `next_fullmoon`.
     - Jiné archetypy nejsou migrací nikdy dotčeny.

3. **Zpětná kompatibilita datového formátu (`PlayerQuests`)**:
   - Přidáno volitelné pole `first_transformation_origin` (string: `"bite" | "elixir" | "legacy_recovery"`).
   - Starší NBT záznamy bez tohoto pole se načtou bez chyby jako `Optional.empty()` a projdou bezpečnou migrací při dalším přihlášení.
