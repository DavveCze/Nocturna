# Nocturna — pravidla pro agenta

## Cíl a stack
- Projekt: Minecraft mód Nocturna (nový projekt od nuly).
- Zamčený stack: Minecraft 26.1.2, NeoForge, Java 25. Verze ani loader nikdy neměň bez výslovného souhlasu.
- Kód piš čistě a modulárně (jádro oddělené od obsahu jednotlivých archetypů).

## Práce se složkou legacy/
- Složka `../legacy/` (Supernaturals_Weaponry, Supernaturals) je STRIKTNĚ READ-ONLY. Nikdy v ní nic neupravuj.
- Používej ji jen jako zdroj herního designu, čísel, lore, textur a nápadů. používej mcp context-mode pro usnadnění a šetření tokenů.
- NIKDY nekopíruj Forge 1.15.2 API ani ukládání hráčského stavu do `static` proměnných.

## Hierarchie dokumentace
- `docs/decisions/` je závazný zdroj pravdy pro současnou Nocturnu.
- `docs/old_models_and_other_files/` je pouze historický archiv a inspirace (včetně `Supernaturals.md` a zdrojových modelů) — nic z něj neimplementuj, pokud o to v promptu výslovně nepožádám.

## Architektonická pravidla
- Veškerý stav hráče (archetyp, forma, XP, body, odemčené schopnosti, cooldowny) patří výhradně konkrétnímu hráči (per-player data attachment), nikdy do statických polí.
- Definice archetypů a schopností jsou sdílené a neměnné (immutable).
- Veškerá herní rozhodnutí (přeměna, použití schopnosti, cooldowny) validuje server; klient pouze posílá požadavky a vykresluje synchronizovaný stav.
- Když vytváříš předmět, efekt, blok cokoliv a nemáš specifikované kde to najdeš, tak NEGENERUJ nové vlastní textury tam, kde existuje originální textura v `legacy`; ve výstupu přesně vypiš, které textury se z `legacy` vzaly a které případně v `legacy` nebyly a poté tě požádám o případnou generaci v našem stylu textur.

## Využívání MCP serverů při vývoji
- **`java-jdtls`**: Java Language Server Protocol (Eclipse JDTLS). Poskytuje rychlou navigaci v kódu, signatury tříd, diagnostiku chyb a dekompilaci NeoForge/Minecraft zdrojů přímo v Gradle cache bez nutnosti manuálního grepu.
- **`nocturna-mod-tools`**: Specializovaný lokální MCP server pro Minecraft assety a data:
  - `validate_minecraft_texture`: Kontroluje rozměry PNG (násobky 16px), poměry stran a existenci `.png.mcmeta` u vertikálních animací.
  - `validate_minecraft_json`: Validuje syntaxi a strukturu datapack JSONů (recepty, tagy, loot tables, modely).
  - `inspect_legacy_asset`: Bezpečný, striktně READ-ONLY náhled textur a souborů z `../legacy/`.
- **`fetch` & `context7`**: Pro živé dotazování oficiální dokumentace NeoForge (docs.neoforged.net) a moderní Minecraft API změny (Data Components, DeferredRegister, AttachmentType, Data Maps), nikdy nehádej API ani nepoužívej zastaralé Forge postupy.
- **`memory`**: Ukládej do grafu klíčová architektonická rozhodnutí, registry IDs (entity, attachments, schopnosti), herní konstanty a návaznosti na legacy archetypy. Před začátkem větší práce ověř stav v paměti (`read_graph`, `search_nodes`).
- **`sequential-thinking`**: Aktivně využívej pro návrh netriviálních subsystémů — síťový handshake/pakety (`PayloadRegistrar`), stavové automaty přeměn/forem, cooldowny a synchronizační toky klient-server.
- **`github`**: Využívej pro práci s commity, pull requesty a inspekci referenčních upstream repozitářů.

## Způsob práce
- Pracuj po malých, ověřitelných krocích. Před větší změnou napiš krátký plán.
- Po každé změně kódu ověř, že projekt jde zkompilovat přes Gradle build.
- Pokud si nejsi jistý přesným API v NeoForge 26.1.2, zkontroluj dekompilované/neobfuskované zdroje v Gradle cache, nehádej.
