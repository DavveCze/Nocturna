# 012: Shared Karma & Questline Engine

## Rozhodnutí
- **Karma (`cz.wolfyr.nocturna.core.karma`)** a **Questline Engine (`cz.wolfyr.nocturna.core.quest`)** jsou implementovány jako archetypově nezávislé systémy v `core`, připravené pro budoucí archetypy (`vampire`, `hunter`).
- Veškerý stav hráče (`karma`, `completedQuests`, `progressCounters`, `lockedBranch`, `activeHiddenPassive`) je uložen v per-player NeoForge Data Attachmentu `PlayerQuests` (`ModAttachments.QUESTS`) s `copyOnDeath` a synchronizací vlastníkovi.
- **Pravidlo viditelnosti `splněné + 1`** (`QuestVisibilityRules`): v `CodexScreen` se zobrazují pouze splněné questy a nejvýše 1 aktuální krok (při karmovém rozcestí pouze větev odpovídající aktuální/uzamčené karmě). Pokud se karma hráče odchýlí od `lockedBranch`, quest je označen jako `SUSPENDED` a hráč může přes `SwitchKarmaBranchPayload` přijmout novou cestu.
- **Werewolf Storyline (`cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests`)**: kompletní větvící se příběhová linie včetně obchodu ztracené stránky s `WildWerewolfEntity`, Good/Neutral/Evil větví, 4 skrytých pasivních skillů (`BEASTLESS`, `CAMOUFLAGE`, `CARNAGE`, `BLOODPACT` — max 1 aktivní přes `SelectHiddenPassivePayload`) a přípravy na budoucí Hunter questy.
