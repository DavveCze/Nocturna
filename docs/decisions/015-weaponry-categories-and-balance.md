# ADR 015: Weaponry Categories, Restrictions & Balanced Melee Arsenal

## Status
Accepted

## Context
Nocturna introduces a structured melee arsenal inspired by `Supernaturals_Weaponry` without duplicating vanilla Minecraft 26.1.2 weapons (such as `Spear`). Players need clear weapon roles, while the future playable Hunter archetype (`nocturna:hunter`) requires a larger specialized arsenal.

## Decision
1. **Weapon Categorization (`cz.wolfyr.nocturna.core.weapon`)**:
   - `WeaponAccess`: `UNIVERSAL` vs. `HUNTER_EXCLUSIVE`.
   - `WeaponStyle`: `LIGHT`, `HEAVY`, `TWO_HANDED`.
   - `WeaponRules`:
     - Non-Hunter players (outside Creative) using `HUNTER_EXCLUSIVE` weapons deal `50%` damage and receive an action-bar warning.
     - `TWO_HANDED` weapons used with an occupied offhand deal `75%` damage (`-25%` penalty).
   - `NocturnaWeaponItem` renders color-coded tooltips for category, style, silver bonus (`2x` vs. supernaturals), and spiritbreaker bonus.

2. **Balanced Arsenal (Iron + Silver)**:
   - **Universal**: `Wide Sword` (`7.5`/`7.0` dmg, `1.3` spd), `Two-Handed Sword` (`9.5`/`9.0` dmg, `1.0` spd, `TWO_HANDED`).
   - **Hunter-Exclusive**:
     - `Nodachi` (`6.0`/`5.5` dmg, `1.8` spd, `+0.5` reach, `25%` bleed 3s)
     - `Double-Headed Axe` (`10.0`/`9.5` dmg, `0.95` spd, `TWO_HANDED`, `50%` 2-block cleave)
     - `War Hammer` (`11.5`/`11.0` dmg, `0.8` spd, `TWO_HANDED`, strong slam knockback)
     - `Fist Boxer` (`4.0`/`3.5` dmg, `2.6` spd, `3x` damage vs. Undead/Vex/Allay)
   - **Silver Rule**: `-0.5` base damage, `~25%` lower durability (`188` vs `250`), tagged in `nocturna:silver_weapons` for the `2x` supernatural multiplier.

3. **NPC Integration**:
   - `HunterEntity`, `MasterHunterEntity`, and `CampLeaderEntity` equip the new silver weapons in their randomized loadouts.
