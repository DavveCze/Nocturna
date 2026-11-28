# Legacy Supernaturals_Weaponry: Inventura předmětů, mechanik, efektů a assetů

Tento dokument doplňuje `legacy-inventory.md`, `legacy-skills.csv` a `legacy-recipes.csv`. Obsahuje ověřené skutečné chování zbraní, prstenů, bomb, statusových efektů, worldgenu a kompletní vizuální inventuru assetů podle kódu `DavveCze/Supernaturals_Weaponry` (Forge 1.15.2, HEAD `5e39d3d`).

---

## 1. Prsteny a Curios doplňky (Curios Integration)

Všechny prsteny dědí z `ModRing` -> `ItemBauble` a implementují `ICurio` (tag `curios:ring`). Maximální stack: 1.

| Předmět / Třída | Nasazení (`onEquipped`) | Sundání (`onUnequipped`) | Nošení tick (`onWornTick`) | Pozorované chování a bugy |
| :--- | :--- | :--- | :--- | :--- |
| **Sea Ring** (`SeaRing.java`) | Aplikuje `Water Breathing` (300 ticků, amp 0) a modifier `SWIM_SPEED` +0.25 (`MULTIPLY_BASE`). | Odstraní `Water Breathing` a odebere modifier `SWIM_SPEED`. | Každých 160 ticků (8 s) obnoví `Water Breathing` (300 ticků). | Funguje konzistentně, bezpečně ukládá a maže attribute modifier. |
| **Bear Ring** (`BearRing.java`) | Zjistí stávající `STRENGTH`. Pokud existuje, nastaví `amplifier = stávající + 2`, jinak `1` (Strength II). Aplikuje `STRENGTH` na 300 ticků. | Odstraní `STRENGTH`. Pokud byl předchozí amp >= 0, zkusí vrátit efekt s `amp - 2`. | Každých 160 ticků obnoví `STRENGTH` (300 ticků) se stávajícím amplifierem. | **Stavová chyba**: proměnná `x` a čítač `t` jsou instanční pole třídy `BearRing` (sdílené mezi stacky jednoho typu předmětu v instanci). Pokud hráč dostane Strength z jiného zdroje, prsten ho trvale obnovuje. |
| **Cheetah Ring** (`CheetahRing.java`) | Zjistí stávající `SPEED`, nastaví `amplifier = stávající + 1`. Aplikuje `SPEED` na 300 ticků. | Odstraní `SPEED`, zkusí vrátit původní s `amp - 1`. | Každých 160 ticků obnoví `SPEED` (300 ticků). | Stejný problém se sdíleným instančním stavem `x` a `t`. |
| **Jaguar Ring** (`JaguarRing.java`) | Zjistí `STRENGTH` a `RESISTANCE`. Nastaví `amp = stávající + 1` pro oba. Aplikuje oba efekty na 300 ticků. | Odstraní oba efekty, vrátí předchozí s `amp - 1`. | Každých 160 ticků obnoví oba efekty, pokud jsou oba aktivní. | Stejný problém se sdíleným instančním stavem `x`, `y`, `t`. |
| **Turtle Ring** (`TurtleRing.java`) | Zjistí `RESISTANCE`. Pokud existuje, `amp = stávající + 2`, jinak `1` (Resistance II). Aplikuje `RESISTANCE` na 300 ticků. | Odstraní `RESISTANCE`, vrátí původní s `amp - 2`. | Každých 160 ticků obnoví `RESISTANCE` (300 ticků). | Stejný problém se sdíleným instančním stavem. |

### Další doplňky
- **ItemBaubleBox** (`ItemBaubleBox.java`): Přenosná šperkovnice s 24 sloty (`SIZE = 24`). Přijímá pouze položky validní pro Curios (`EquipmentHandler.instance.isAccessory(stack)`). Otevírá GUI na pravé kliknutí. Ukládá obsah přes `ItemStackHandler` capability.
- **ModNeklace** (`ModNeklace.java`): Prázdný skeleton třídy dědící z `ItemBauble`. V `RegistryHandler` není registrován žádný konkrétní náhrdelník.

---

## 2. Zbraně, nástroje a materiály

Zbraně jsou rozděleny podle materiálů (`ModItemTier`) a typů zbraní.

### Materiálové tiery (`ModItemTier`)
- **SILVER**: Harvest level 1, Durability 250, Efficiency 8.0f, Damage bonus 1.0f, Enchantability 12, Oprava: `silver_ingot`.
- **WHITE_GOLD**: Harvest level 2, Durability 145, Efficiency 5.5f, Damage bonus 0.0f, Enchantability 23, Oprava: `wg_ingot`.
- **IRON** (Vanilla `ItemTier.IRON`): Harvest level 2, Durability 250, Efficiency 6.0f, Damage bonus 2.0f, Enchantability 14.

### Speciální materiálové mechaniky (`ModWeapon.java`)
1. **Silver (Stříbro)**:
   - Metoda: `performSpecial_Silver(stack, target, attacker, baseDamage)`
   - Podmínka: `target.isEntityUndead() || target.getCreatureAttribute().equals(ModCreatureAttribute.Supernatural)`
   - Skutečný efekt: Způsobí **dvojnásobné poškození** (`baseDamage * 2`) přes `DamageSource.causePlayerDamage` nebo `causeMobDamage`.
   - **Kritický detail**: Toto poškození je způsobeno **navíc** k běžnému zásahu mečem (při `hitEntity`), jde tedy o dodatečný separátní damage hit.
2. **White Gold (Bílé zlato / Čistota)**:
   - Metoda: `performSpecial_WG(stack, target, attacker, baseDamage)`
   - Skutečný efekt: Působí průrazné poškození přes vlastní zdroj `ModDamageSources.PURITY` (který má `.setMagicDamage().setDamageBypassesArmor()`).
   - Výpočet poškození:
     - Pokud cíl má diamantové brnění: zohledňuje Armor Toughness $x$, spočítá redukovaný $vanillaDMG$ a udělí $Damage + vanillaDMG + vanillaDMG \times 0.49 + 1$.
     - Bez diamantového brnění: udělí $Damage + vanillaDMG + vanillaDMG \times 0.49$.
     - Tím dochází k ignorování brnění s kompenzací za redukci.

### Typy zbraní
1. **ModWeapon** (Běžné meče a broadswordy):
   - Rozšiřuje `SwordItem`. Základní damage: `tier.getAttackDamage() + damage + 1`.
   - Při zásahu spouští materiálovou mechaniku Silver nebo White Gold.
2. **Two_Handed** (Obouruční zbraně: Longsword, Double Axe, Spear):
   - Rozšiřuje `ModWeapon`.
   - V `inventoryTick`:
     - Pokud hráč drží zbraň v hlavní ruce a **ve vedlejší ruce (offhand) má jakýkoliv předmět**, aplikuje záporný modifier na `MOVEMENT_SPEED` (`-speed_mod`, operace `MULTIPLY_TOTAL`).
     - Pokud je offhand prázdná nebo zbraň není držena, postih se odstraní.
   - Hodnoty postihu za obsazenou offhand:
     - `silver_longsword`: speed penalty 0.20 (damage 10, spd -3.15f)
     - `silver_da` (Double Axe): speed penalty 0.25 (damage 9, spd -2.90f)
     - `silver_spear`: speed penalty 0.15 (damage 6, spd -2.20f)
     - `wg_longsword`: speed penalty 0.24 (damage 8, spd -3.35f)
     - `wg_da`: speed penalty 0.28 (damage 9, spd -3.00f)
     - `wg_spear`: speed penalty 0.15 (damage 6, spd -2.35f)
     - `iron_longsword`: speed penalty 0.26 (damage 10, spd -3.55f)
     - `iron_da`: speed penalty 0.30 (damage 9, spd -3.20f)
     - `iron_spear`: speed penalty 0.20 (damage 6, spd -2.40f)
3. **DaggerWeapon** (Dýky):
   - Rozšiřuje `ModWeapon` (damage 0, rychlost útoku -1.8f až -2.1f).
   - Při zásahu má **20% šanci** způsobit efekt `Bleeding` (duration 10 000 ticků, amplifier +1 až do max 3 = Bleeding IV).
   - Následně provede i materiálový speciál (Silver / WG).
4. **TDagger** (Vrhací dýky: `iron_tdagger`, `silver_tdagger`, `wg_tdagger`):
   - Dědí z `Item`. Max stack: 12.
   - Pravé tlačítko: vystřelí entitu `DaggerEntity` (rychlost 1.5, nepřesnost 2.5). Odečte 1 kus.
   - `DaggerEntity` při dopadu na entitu:
     - 20% šance na aplikaci `Bleeding` (10 000 ticků, max amp 3).
     - Základní poškození: 3.
     - Pokud je Silver: vyvolá `performSpecial_Silver(..., 3)`.
     - Pokud je White Gold: vyvolá `performSpecial_WG(..., 3)`.
     - **Bug v kódu**: Přímé poškození `entity.attackEntityFrom(causeThrownDamage, 3)` je zakomentované. U železné vrhací dýky tak entita nedostane přímé poškození hodem, pouze případný Bleeding!

---

## 3. Bomby a vrhací výbušniny (`Granade.java`, `BombEntity.java`)

Všechny granáty mají max stack: 3. Vystřelují se pravým tlačítkem rychlostí 0.8 s nepřesností 5.0.

| Granát | Poloměr výbuchu | Oheň (`FireActive`) | Jed (`PoisonActive`) | Chování při dopadu (`BombEntity.onImpact`) |
| :--- | :--- | :--- | :--- | :--- |
| **Grenade** (`grenade`) | 2.25 | Ne (`false`) | Ne (`false`) | Standardní exploze typu `BREAK` o síle 2.25. |
| **Fire Grenade** (`grenade_fire`) | 1.50 | Ano (`true`) | Ne (`false`) | Vytvoří explozi o síle 1.50 a zapálí okolní bloky. |
| **Poison Grenade** (`grenade_poison`) | 1.00 | Ne (`false`) | Ano (`true`) | Exploze o síle 1.00 + vytvoří `AreaEffectCloudEntity` s `Potions.POISON` (poloměr 1.5, trvání 50 ticků = 2.5 s). |

---

## 4. Efekty, lektvary a léčení

### Bleeding (`BleedingEffect.java`, `BleedingEffectInstance.java`)
- **ID**: `snweaponry:bleeding`, typ: `HARMFUL`, barva: 4393481.
- **Mechanika poškození**: Způsobuje 1.0F magického poškození (`DamageSource.MAGIC`).
- **Frekvence ticků (`isReady`)**: $j = 120 \gg amplifier$.
  - Amplifier 0 (Bleeding I): poškození každých 120 ticků (6,0 s).
  - Amplifier 1 (Bleeding II): poškození každých 60 ticků (3,0 s).
  - Amplifier 2 (Bleeding III): poškození každých 30 ticků (1,5 s).
  - Amplifier 3 (Bleeding IV): poškození každých 15 ticků (0,75 s).
- **Léčba (`curativeItems`)**: `BleedingEffectInstance` přepisuje kurativní předměty výhradně na `snweaponry:bandage`. Mléko ani jiné vanilla lektvary Bleeding neodstraní.

### Bandage (`Bandage.java`)
- Max stack: 3.
- Pravé tlačítko:
  - Zkontroluje aktivní efekty hráče na řetězec `"Bleeding"` a odstraní `ModEffects.BLEEDING`.
  - Vyléčí hráče o náhodnou hodnotu: $heal = (random \times 2.0) + 2.0$ (tedy 2.0 až 4.0 HP, tj. 1 až 2 srdíčka).
  - Spotřebuje 1 obvaz (`stack.shrink(1)`).

### Magic Exhaustion (`MagicExhaustionEffect.java`)
- **ID**: `snweaponry:magic_exhaustion`, typ: `NEUTRAL`, barva: 3115194.
- **Frekvence**: $j = 6 \gg amplifier$ (velmi rychlé, každých 6 ticků).
- **Chování**: Odstraňuje z entity VŠECHNY aktivní lektvarové efekty **kromě**:
  - `snweaponry:magic_exhaustion`
  - `snweaponry:bleeding`
  - `minecraft:poison`
  - `minecraft:hunger`
  - `minecraft:saturation`

### Wolf's Gift (`WolfGiftEffect.java`)
- **ID**: `snweaponry:wolf_gift`, typ: `NEUTRAL`.
- **Attribute modifier**: `SharedMonsterAttributes.MOVEMENT_SPEED` +0.2F (`MULTIPLY_TOTAL`).
- **Léčení**:
  - Pokud cíl nemá plné zdraví: `entityLivingBaseIn.heal(1.0F)` (půl srdíčka).
  - Frekvence ticků: $j = 50 \gg amplifier1$.
    - Při amp 0: $amplifier1 = 1 \implies j = 25$ ticků (1,25 s).
    - Při amp 1: $amplifier1 = 1 \implies j = 25$ ticků.
    - Při amp 2: $amplifier1 = 2 \implies j = 12$ ticků (0,6 s).

### Elixir de Lycanis (`Elixir_Lycanis.java`)
- PotionItem, max stack: 1.
- Vypití (`onItemUseFinish`):
  - Negativní efekty vždy:
    - `Wither III` (amplifier 2) na 150 ticků (7,5 s).
    - `Blindness I` (amplifier 0) na 100 ticků (5,0 s).
    - `Nausea II` (amplifier 1) na 180 ticků (9,0 s).
    - `Slowness III` (amplifier 2) na 150 ticků (7,5 s).
  - Přeměna:
    - Podmínka: `getPlayer().canTransformW && getPlayer().type == null`.
    - Šance: **55 %** (`Math.random() * 100 <= 55`).
    - Úspěch: nastaví `getPlayer().type = Werewolf` a `canTransformW = false`.

---

## 5. Svět, generování rud a bloky

### Generování rud (`ModOreGen.java`)
Generuje se ve všech biomech kromě Netheru a The Endu:

| Ruda | Omezení biomů | Počet žil (`count`) | Výška min (`bottomOffset`) | Top offset | Výška max | Velikost žíly (`size`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Silver Ore** | Všechny standardní biomy | 18 | 15 | 5 | Y=45 | 5 |
| **White Gold Ore** | Pouze `EXTREME_HILLS`, `ICY`, `PLAINS` | 10 | 8 | 2 | Y=24 | 4 |
| **Amethyst Ore** | Všechny standardní biomy | 7 | 10 | 5 | Y=35 | 3 |
| **Mana Ore** | Pouze `JUNGLE`, `MESA`, `FOREST`, `TAIGA` | 15 | 24 | 5 | Y=55 | 4 |

### Sunlight Collector (`SunlightCollector.java`, `SunlightCollectorBlock.java`)
- Vstup: slot 0 přijímá `glass_globe`.
- Výstup: slot 1 produkuje `glass_globe_full`.
- Logika plnění: Každých 10 ticků zkontroluje:
  - `world.getDayTime() > 15000` (zamýšleno jako den, ale v Minecraftu 15 000 je půlnoc!).
  - `!world.isRaining() && !world.isThundering()`.
  - Pokud platí, zvýší čítač `t` o 1. Při dosažení `t == 100` přemění baňku na plnou.
- **Chyby v kódu**:
  - Test času nepoužívá modulo 24 000, po prvním dni hodnota roste neomezeně.
  - Slotová persistence v `read`/`write` ukládá `Item1`/`Item2`, ale čte `item1`/`item2` a obě zapisuje do slotu 0.

### Injektované Loot Tables (kapky z entit a truhel)
1. `inject/wolf.json`: Vlk má 45% šanci na `wolf_fur` (0-1 ks) a 5% šanci na `wolf_heart` (0-1 ks) + looting bonus.
2. `inject/polar_bear.json`: Lední medvěd má 65% šanci na `bear_fang` (0-1 ks) + looting bonus.
3. `inject/dolphin.json`: Delfín má 55% šanci na `dolphin_fin` (0-1 ks) + looting bonus.
4. `inject/grass.json`: Tráva (`blocks/grass`) má 50% šanci na `druid_leaf` při zničení.
5. `inject/pillager_outpost.json`: Truhla v Pillager Outpost má 80% šanci na `codex_lycanis` (0-1 ks).
6. `inject/stronghold_library.json`: Truhla ve Stronghold Library má 10% šanci na `codex_lycanis` (0-1 ks).

---

## 6. Inventura vizuálních assetů (`assets/`)

### Modely
1. **Java modely**:
   - `Werewolf_WolfModel.java`: Rozšiřuje `WolfModel<Werewolf_Wolf>` (používá standardní geometrii vanilkového vlka bez vlastních kostí či animací).
   - `Werewolf_WolfRender.java`: Renderer pro mob `Werewolf_Wolf`, mapuje texturu `textures/entity/werewolf/werewolf_wolf.png`.
   - **Absence hráčského modelu**: V kódu neexistuje ŽÁDNÝ `RenderPlayerEvent`, žádný model přeměněného hráče, ani žádné Blockbench modely (`.bbmodel`) či GeckoLib/Molang animace.
2. **JSON modely bloků** (8 souborů v `assets/snweaponry/models/block/`):
   - `amethyst_ore.json`, `mana_ore.json`, `silver_block.json`, `silver_ore.json`, `sunlight_collector.json`, `wg_block.json`, `wg_block_side.json`, `wg_ore.json`.
3. **JSON modely předmětů** (72 souborů v `assets/snweaponry/models/item/`):
   - Standardní 2D modely s `"parent": "item/generated"`.

### Textury a jejich přiřazení
Celkem evidováno 77 textur v PNG formátu:

| Kategorie | Soubory | Patří vlkodlakovi? | Poznámka |
| :--- | :--- | :---: | :--- |
| **Entity** | `textures/entity/werewolf/werewolf_wolf.png` | **ANO** | 64x32 textura pro mob vlkodlačího vlka. |
| **Root resources** | `Swolf.png` | **ANO** | 32x32 textura vlka v kořenu resources (vývojový artefakt). |
| **Předměty vlkodlaka** | `codex_lycanis.png` | **ANO** | Kniha vlkodlačího řádu. |
| | `wolf_fur.png` | **ANO** | Vlčí kožešina (drop z vlků). |
| | `wolf_heart.png` | **ANO** | Vlčí srdce (vzácný drop z vlků). |
| | `eli_lycan.png` | **ANO** | Elixir de Lycanis (lektvar přeměny). |
| **Efekty vlkodlaka** | `textures/mob_effect/wolf_gift.png` | **ANO** | Ikona efektu Wolf's Gift. |
| **Obecné efekty** | `textures/mob_effect/bleeding.png` | Částečně | Využíváno schopností Bleeding i dýkami. |
| | `textures/mob_effect/magic_exhaustion.png` | Ne | Magické vyčerpání. |
| **Brnění** | `textures/models/armor/wg_layer_1.png` | Ne | Textura zbroje z bílého zlata (vrstva 1). |
| | `textures/models/armor/wg_layer_2.png` | Ne | Textura zbroje z bílého zlata (vrstva 2 - kalhoty). |
| **Bloky** | `amethyst_ore.png`, `mana_ore.png`, `silver_block.png`, `silver_ore.png`, `wg_block_side.png`, `wg_block_top.png`, `wg_ore.png` | Ne | Textury bloků a rud. |
| **GUI** | `textures/gui/sunlight_collector_gui.png` | Ne | Rozhraní sběrače slunečního světla. |
| **Ostatní zvířecí části** | `bear_fang.png`, `dolphin_fin.png`, `jaguar_fang.png`, `jaguar_fur.png`, `lizard_heart.png`, `lizard_scales.png`, `ocelot_talon.png`, `bird_wing.png`, `druid_leaf.png`, `mountain_ash.png` | Ne | Materiály pro talismany a prsteny jiných zvířat. |
| **Kovové zbraně a díly** | Silver, White Gold a Iron zbraně, čepele, rukojeti, hroty, sekery, bomby, obvaz | Ne | Zbraňový a zbrojní arzenál. |

### Částice
- `assets/snweaponry/particles/level_up_particle.json`: Jediná definovaná částice pro level up (odkazuje na `snweaponry:level_up_particle`).
