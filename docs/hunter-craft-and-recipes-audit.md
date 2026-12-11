# Nocturna Recipe & Survival Obtainability Audit (Phase 24A)

## 1. Item & Weapon Obtainability Table

Every item and weapon registered in `ModItems.java` audited against `data/nocturna/recipe/`, `data/nocturna/advancement/recipes/`, and `assets/nocturna/patchouli_books/bestiary/`.

| Item ID | Category | Recipe JSON exists? | Recipe unlock advancement exists? | Bestiary entry exists? | Survival obtainability status |
| --- | --- | --- | --- | --- | --- |
| `nocturna:bandage` | Consumable / Support | No | No | Mentioned (`gear_and_pendants`) | **Not craftable** (chest loot / NPC only) |
| `nocturna:moon_pendant` | Accessory / Werewolf | No | No | Yes (`gear_and_pendants`) | **Not craftable** (loot / command only) |
| `nocturna:wolf_fur` | Material / Drop | N/A (mob drop) | N/A | Mentioned (`wild_werewolf`) | Obtainable (Wild Werewolf drop) |
| `nocturna:wolf_heart` | Material / Drop | N/A (mob drop) | N/A | Mentioned (`wild_werewolf`) | Obtainable (Wild Werewolf drop) |
| `nocturna:elixir_de_lycanis` | Consumable / Werewolf | Yes (`elixir_de_lycanis.json`) | No | Yes (`werewolf`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:codex_lycanis` | Guide / Progression | Yes (`codex_lycanis.json`) | No | Yes (`karma_system`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_ore` | Block / Ore | N/A (worldgen) | N/A | Mentioned (`silvercraft`) | Obtainable (mining) |
| `nocturna:deepslate_silver_ore` | Block / Ore | N/A (worldgen) | N/A | Mentioned (`silvercraft`) | Obtainable (mining) |
| `nocturna:silver_block` | Block / Storage | Yes (`silver_block.json`) | No | No | Craftable (hidden in Vanilla recipe book) |
| `nocturna:raw_silver` | Material | N/A (ore drop) | N/A | Mentioned (`silvercraft`) | Obtainable (mining Silver Ore) |
| `nocturna:silver_ingot` | Material | Yes (smelting/blasting/block/nuggets) | No | Yes (`silvercraft`) | Obtainable (smelting / blasting / crafting) |
| `nocturna:silver_nugget` | Material | Yes (`silver_nugget.json`) | No | Yes (`silvercraft`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_sword` | Weapon / Silver | Yes (`silver_sword.json`) | No | Yes (`silvercraft`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_dagger` | Weapon / Silver | Yes (`silver_dagger.json`) | No | Yes (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:iron_wide_sword` | Weapon / Universal | Yes (`iron_wide_sword.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_wide_sword` | Weapon / Universal | Yes (`silver_wide_sword.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:iron_two_handed_sword` | Weapon / Universal | Yes (`iron_two_handed_sword.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_two_handed_sword` | Weapon / Universal | Yes (`silver_two_handed_sword.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:iron_nodachi` | Weapon / Hunter | Yes (`iron_nodachi.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_nodachi` | Weapon / Hunter | Yes (`silver_nodachi.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:iron_double_axe` | Weapon / Hunter | Yes (`iron_double_axe.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_double_axe` | Weapon / Hunter | Yes (`silver_double_axe.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:iron_war_hammer` | Weapon / Hunter | Yes (`iron_war_hammer.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_war_hammer` | Weapon / Hunter | Yes (`silver_war_hammer.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:iron_fist_boxer` | Weapon / Hunter | Yes (`iron_fist_boxer.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:silver_fist_boxer` | Weapon / Hunter | Yes (`silver_fist_boxer.json`) | No | Mentioned (`gear_and_pendants`) | Craftable (hidden in Vanilla recipe book) |
| `nocturna:bestiary` (Patchouli) | Guide / Optional | Yes (`bestiary.json`) | No | Self | Craftable (hidden in Vanilla recipe book) |
| `nocturna:*_spawn_egg` (4x) | Creative / Admin | N/A | N/A | N/A | Creative only |

---

## 2. Why Players Don't See Recipes in the Vanilla Recipe Book

1. **Missing `data/nocturna/advancement/recipes/`**:
   In Vanilla Minecraft, the Recipe Book only reveals a recipe to a player once a corresponding recipe-unlock advancement grants it (typically triggered by `minecraft:inventory_changed` on key ingredients like `nocturna:silver_ingot` or `minecraft:iron_ingot`). Because `src/main/resources/data/nocturna/advancement/recipes/` does not exist yet, players in Survival never unlock Nocturna recipes in their Recipe Book unless they already know the exact grid pattern.
2. **Missing Survival Recipes**:
   - `nocturna:bandage` has no crafting recipe (e.g. Paper/Wool + String/Honeycomb), making Hunter Support (`field_medic`, `field_preparation`) dependent on chest loot or NPCs.
   - `nocturna:moon_pendant` has no crafting recipe (e.g. Silver Ingots + Wolf Heart / Amethyst), making Werewolf voluntary transformation uncraftable in pure Survival.

---

## 3. Proposed Shared Hunter Crafting Components (Multi-Step Crafting)

To make specialist Hunter weapons feel earned without creating circular quest dependencies (where a quest requires a weapon that requires a quest):

1. **`nocturna:reinforced_haft`** (Reinforced Haft)
   - *Recipe*: Sticks + Iron Nuggets / Leather.
   - *Used in*: `iron_war_hammer`, `silver_war_hammer`, `iron_double_axe`, `silver_double_axe`, `iron_nodachi`, `silver_nodachi`.
2. **`nocturna:forged_blade_blank`** (Forged Blade Blank)
   - *Recipe*: Iron Ingots + Coal/Charcoal (or Smelting/Blasting).
   - *Used in*: `iron_wide_sword`, `iron_two_handed_sword`, `iron_nodachi`, `iron_fist_boxer`.
3. **`nocturna:silver_binding`** (Silver Binding)
   - *Recipe*: Silver Ingot + Silver Nuggets + String/Leather.
   - *Used in*: `silver_wide_sword`, `silver_two_handed_sword`, `silver_nodachi`, `silver_double_axe`, `silver_war_hammer`, `silver_fist_boxer`, `moon_pendant`.
