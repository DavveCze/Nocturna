# Nocturna: inventura Supernaturals_Weaponry, první průchod

Datum: 2026-11-28
Repozitář: DavveCze/Supernaturals_Weaponry
Větev: master
Pozorovaný HEAD: 5e39d3ded243178a1e3e146a4b717921375554e6
Čtení proběhlo přes GitHub konektor z master; nikoli lokální checkout připnutý k SHA. Kód nebyl kompilován ani spuštěn. Do GitHubu nebylo zapisováno.

## Metodika a limity
Toto je doložená kompletní statická inventura kódu a assetů starého projektu. Odděluje deklarace, těla metod, zapojení a skutečně otestované chování.
Všechny zdrojové soubory Java (73 souborů) a prostředky (259 souborů) byly zkontrolovány přímo v lokálním checkoutu.
- Kompletní tabulka schopností: [legacy-skills.csv](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-skills.csv)
- Kompletní tabulka receptů: [legacy-recipes.csv](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-recipes.csv)
- Detailní katalog předmětů, mechanik a assetů: [legacy-items.md](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-items.md)
- Manifest inventury: [legacy-manifest.json](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-manifest.json)

## Shrnutí
Nejrozpracovanější archetyp je vlkodlak. Vampire a Hunter existují v hráčském enumu, neznamená to hotové schopnosti těchto tříd. Projekt spojuje příběhový deník a advancementy s oddělenou XP progresí. Nejde o čistě questové levelování.

## Schopnosti
Přesný katalog je v přiloženém CSV. Registrační seznam obsahuje 19 jmen; netvrdit, že všech 19 je funkčních. Parent a cost jsou pole anonymních implementací a samotná jejich existence nedokazuje vynucování závislostí nebo placení bodů.
Transformation.useSkill prochází pouze active_skillList. Řada eventových použití pasivních skillů proto neprovede jejich onUse. Zachovat herní záměr, ne tento dispatch.
Wolf_form, Regeneration a Poison_Reduction_I jsou základní dovednosti v addBasicSkills.
Cooldowny jsou čítače volání s modulo 60 nebo 300, nikoli spolehlivě sekundy nebo herní ticky. Aktivní buffy nemají z přečtených definic jednoznačně určenou dobu trvání.

## Progrese
Transformation.Werewolf.levelCap = 10.
Uložené XP prahy: [150,400,750,1150,1700,2400,3600,5700,8500].
Přirozená interpretace: kumulativní prahy pro levely 2 až 10; algoritmus checkLevel má opakované změny levelu v sestupném cyklu, takže toto není ověřená skutečná výsledná křivka.
ModPlayerEntity.giveExperiencePoints přidává XP do LevelXp. checkLvlUp zamýšlí běžně +1 bod a při dosažení levelu 10 +5 bodů; vícenásobný level-up vyžaduje nové testy.
NBT klíče: transformation_name, transformation_level, transformation_state, transformation_skills, transformation_type, transformation_xp, transformation_sp, can_werewolf, can_vampire, can_hunter.
initPlayer(false) nuluje LevelXp a LevelPoints. V předchozím průchodu login nejprve načítal data a pak volal initPlayer(false), což může načtený progres resetovat.

## Vlkodlačí cesta
1. root advancement vyžaduje codex_lycanis v inventáři (ne samotné čtení knihy) i children_block.
2. quest_1 vyžaduje transform_into WEREWOLF a parent_done root.
3. quest_2 vyžaduje FULL_MOON a parent_done quest_1; odměna experience 100.
Text knihy: volba pokousání nebo Elixire de Lycanis, následně čekání na úplněk.
Elixir_Lycanis: při canTransformW a prázdném type uspěje při random*100 <=55; následně nastaví Werewolf a zruší canTransformW. Nezávisle na úspěchu aplikuje Wither 150/amplifier2, Blindness100/0, Nausea180/1, Slowness150/2.
První úplněk v ModPlayerEntity přidává Wither100/5, Blindness100/5, Nausea150/5, Slowness100/15, Weakness250/2. Pod levelem5 zkouší vynutit Wolf_form.
Předchozí průchod eventů: infekce měla test random*100<=5, ale handler ověřoval getLastAttackedEntity místo spolehlivého zdroje příchozího útoku. Není doloženo, že implementace vynucovala pokousání za úplňku podle lore.

## Deník a lore
Patchouli adresáře: codex_lycanis, codex_lamias, test_book. Samotná složka codex_lamias není důkaz hotové upíří cesty.
Lycanis entries/quest_category obsahuje quest_1 a quest_2. Přečtený quest_2 je odemčen advancementem quest_1 a jeho turnin i quest trigger směřují na quest_2.
Anglická lokalizace obsahuje názvy My choice a Weird Feelings, popisy postupné síly, rychlosti a chuti na čerstvé maso.
Původní motto zdůrazňuje chaos, smečku, prokletí a měsíc. Zachovat atmosféru osobních poznámek; nepřepisovat automaticky generickými RPG questy.

## Obsah registrovaný v RegistryHandler
Materiály: stříbro, white gold, mana crystal, vlastní amethyst a brushed amethyst.
Výrobní části: blade, handle, haft, spike, axe_head.
Brašničky: leather, mountain ash, cursed wood, silver dust (registrace obyčejných ItemBase, nikoli důkaz bariérové mechaniky).
Aktivní předměty: bandage, glass_globe, glass_globe_full, tři bomby, eli_lycan.
Organické zdroje: wolf_fur, wolf_heart, bear_fang, dolphin_fin, jaguar_fur, jaguar_fang, bird_wing, ocelot_talon, lizard_scale, lizard_heart, druid_leaf.
Zbraně/nástroje: silver a white gold mají dagger, pickaxe, axe, sword, longsword, double axe, throwing dagger, spear, broadsword; iron registruje dagger, longsword, double axe, throwing dagger, spear, broadsword.
Prsteny: sea, jaguar, cheetah, bear, turtle. Přečtené chování SeaRing: Water Breathing, swim speed MULTIPLY_BASE 0.25, odstranění modifieru po sejmutí. Ostatní efekty neověřeny.
Další: Codex Lycanis, transformation_book, white-gold armor ve čtyřech slotech.
Bloky: silver_block, wg_block, silver_ore, wg_ore, mana_ore, amethyst_ore, sunlight_collector; odpovídající block items.
Zakomentované registrace (například scream_in_a_bottle) nejsou aktivní obsah.
ModEntities registruje werewolf_wolf a dva projektily: iron_tdagger_e a grenade. AI/modely nebyly auditovány.
Adresář recipes byl vypsán; obsah jednotlivých receptů dosud nebyl přečten. Nelze tvrdit kompletní extrakci receptur.

## Sunlight Collector
Přečtená block entity má dva sloty, přijímá glass_globe a vyrábí glass_globe_full. Kontroluje čas a déšť/bouřku. Progres zvyšuje jednou za 10 ticků, cíl100, tedy nominálně1000 ticků vhodných podmínek.
Implementace testuje absolutní getDayTime()>15000 bez modulo24000 a bez testu odkrytého nebe. Není to spolehlivý test slunečního světla.
Ukládá Item1/Item2, načítá item1/item2 a oba do slotu0. Navíc současně používá items a ItemStackHandler. Před migrací nutno sjednotit inventář a opravit persistenci.

## Návrh migrace (nové doporučení, ne původní obsah)
Zachovat archetyp, formu a stupeň evoluce jako tři samostatné koncepty. Příslušnost k vlkodlakům nezaniká přepnutím do lidského modelu.
Každý hráč vlastní své XP, body, odemčení, cooldowny a questový progres. Sdílené definice jsou neměnné.
Nová stabilní ID místo číselných pozic, například nocturna:werewolf/wolf_form.
Nedělat tichý rebalance. Původní hodnoty nejprve přenést do datových referencí, chyby implementace popsat odděleně.
První slice: Codex -> volba cesty -> nákaza -> úplněk -> Wolf Form -> tři malé větve -> uložení/respawn/dva hráči. Cure je požadavek z uživatelova konceptu, nikoli nalezená hotová implementace.
Budoucí rozdělení: core, werewolves, vampires, hunters/armory, relics. Všechny recepty a postupy musí mít funkční cestu se svými deklarovanými závislostmi; návrh rozdělení se má ověřit konkrétními závislostmi obsahu.

## Stav inventury po 2. průchodu
Inventura zdrojového kódu a prostředků je nyní kompletní:
- Nezkrácený `Skills.java` a `Skill.java`: všech 19 schopností doloženo v [legacy-skills.csv](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-skills.csv).
- Utrácení bodů schopností a předchůdci: ověřeno, že se v kódu nevynucují ani neutrácí.
- Advancementy a Patchouli knihy: prověřeny všechny soubory pro werewolf, vampire i hunter.
- Recepty a loot tables: všech 50 receptů a 12 loot tabulek doloženo v [legacy-recipes.csv](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-recipes.csv) a [legacy-items.md](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-items.md).
- Prsteny, zbraně, bomby, efekty (včetně Bleeding) a worldgen: doloženy v [legacy-items.md](file:///home/david/Projekty/Nocturna-dev/nocturna/docs/legacy-items.md).
- Modely, animace a textury: prověřeny v `assets/`; ověřena absence animací a hráčského modelu přeměny.

## Zdrojové soubory
Všechny cesty Java níže mají prefix src/main/java/com/darkhoundsstudios/supernaturalsweaponry/:
- entities/player/transformations/Skills.java (zkrácený výstup)
- entities/player/transformations/Transformation.java
- entities/player/ModPlayerEntity.java
- items/useable/Elixir_Lycanis.java
- util/RegistryHandler.java
- entities/ModEntities.java
- items/curios/rings/SeaRing.java
- tileentity/other/SunlightCollector.java
Resource prefix: src/main/resources/:
- assets/snweaponry/lang/en_us.json
- data/snweaponry/advancements/werewolf/{root,quest_1,quest_2}.json
- data/snweaponry/patchouli_books/codex_lycanis/en_us/entries/quest_category/quest_2.json
- seznamy adresářů recipes, advancements a patchouli_books
Předchozí průchod: events/ModEventBusEvents.java a SupernaturalWeaponry.java.
