# ADR 007: Combat Balance & Form-Scaled Passives (Werewolf)

## Status
Accepted

## Context
Playtesting revealed two critical balance issues with the Werewolf archetype:
1. A maxed-out `Dire_form` (`Strength III` + `Armor III`) could not tank an Iron Golem (100 HP, 15–21.5 dmg/hit) without kiting, dying in ~2.5 seconds due to low effective armor against high single-hit damage (10 armor, 8 toughness, 35 HP).
2. Passive modifiers in `SkillService.applyPassiveModifiers` (`Strength I–III`, `Armor I–III`) applied identically in `HUMAN`, `WOLF`, and `DIRE` forms, making `HUMAN` form in Netherite armor overly strong and `WOLF` form (intended as a fast scout with `wolf_armor`) tankier than intended.

## Mathematical Simulation (Minecraft 1.9+ / 26.1.2 Formulas)

### Formulas Used
- **Armor & Toughness:**
  $$\text{effArmor} = \min\left(20, \max\left(\frac{\text{armor}}{5}, \text{armor} - \frac{4 \cdot \text{dmg}}{\text{toughness} + 8}\right)\right)$$
  $$\text{dmg}_{\text{afterArmor}} = \text{dmg} \cdot \left(1 - \frac{\text{effArmor}}{25}\right)$$
- **Protection IV (Full Netherite, EPF = 16):** $64\%$ reduction ($\times 0.36$) applied after armor.
- **Dire Passive Regeneration:** `Regeneration III` (from `Faster Regeneration` + Dire +1 tier) = `2.0 HP / 2s` = `1.0 HP/s` direct heal.

### Tuned `Dire_form` Stats (Maxed)
- **Max Health:** `44.0 HP` (`20.0` base + `24.0` `DIRE_FORM_HEALTH_BONUS`)
- **Armor:** `20.0` (`11.0` `DIRE_FORM_ARMOR_BONUS` + `9.0` `Armor III`)
- **Armor Toughness:** `8.0` (`Armor III`)
- **Attack Damage:** `13.0` (`1.0` base + `8.0` `DIRE_FORM_DAMAGE_BONUS` + `4.0` `Strength III`)

### Simulation Results (Normal Night, No Kiting)

| Matchup | Attacker -> Target (per hit) | Net DPS | TTK | Outcome |
| :--- | :--- | :--- | :--- | :--- |
| **1. Dire vs. Iron Golem** (100 HP, 18.25 avg dmg, 1.0 hit/s) | Golem -> Dire: `6.98` | `5.98 HP/s` | Dire: `7.36 s` / Golem: `4.55 s` | **Dire wins cleanly** (~38% HP left) |
| **2. Dire vs. Full Netherite Prot IV + Sharp V** (20 HP, 20 armor, 12 tough, 64% EPF, 11 dmg @ 1.6/s) | Neth -> Dire: `3.41` / Dire -> Neth: `1.42` | `4.46` vs `2.85 HP/s` | Dire: `9.87 s` / Neth: `7.03 s` | **~58:42 (~60:40) for Dire** |
| **3. Dire vs. Full Netherite Prot IV + Silver Sword** (6 dmg × 2.5 = 15 raw @ 1.6/s + Bleeding ~1.0 DPS) | Silver -> Dire: `5.25` / Dire -> Neth: `1.42` | `8.40` vs `2.85 HP/s` | Dire: `5.24 s` / Neth: `7.03 s` | **~57:43 for Silver** (clear counter) |

## Form-Scaled Passive Bonuses (`SkillService.calculatePassiveBonuses`)

| Form | Strength I / II / III (Attack Damage) | Armor I / II / III (Armor) | Armor I / II / III (Toughness) |
| :--- | :--- | :--- | :--- |
| `HUMAN` | `+0.5 / +1.0 / +1.5` | `0.0` | `0.0` |
| `WOLF` | `+1.0 / +2.0 / +3.0` | `0.0` (uses `wolf_armor`) | `+1.0 / +2.0 / +4.0` |
| `DIRE` | `+2.0 / +3.0 / +4.0` | `+3.0 / +6.0 / +9.0` | `+2.0 / +4.0 / +8.0` |

## Decision
1. Update `NocturnaConstants`: `DIRE_FORM_HEALTH_BONUS = 24.0`, `DIRE_FORM_ARMOR_BONUS = 11.0`, `DIRE_FORM_DAMAGE_BONUS = 8.0`. Keep `WEREWOLF_SILVER_DAMAGE_MULTIPLIER = 2.5F`.
2. Refactor `SkillService.applyPassiveModifiers(ServerPlayer)` to delegate to a pure, testable `calculatePassiveBonuses(Identifier form, PlayerProgression prog)` returning `PassiveBonuses(double attackDamage, double armor, double armorToughness)`.
3. Ensure `SkillService.applyPassiveModifiers(player)` is called on every form transition in `TransformationManager` (`revertToHuman`, `transformToWolf`, `transformToDire`) and cleans up `MODIFIER_ARMOR` when switching to `HUMAN` or `WOLF`.
