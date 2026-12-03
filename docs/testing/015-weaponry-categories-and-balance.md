# Testing 015: Weaponry Categories, Restrictions & Balanced Melee Arsenal

## Automated Tests
- `WeaponRulesTest` (`./gradlew test`):
  - `HUNTER_EXCLUSIVE` 50% damage penalty for non-Hunters (bypassed in Creative and for `nocturna:hunter`).
  - `TWO_HANDED` offhand `-25%` damage penalty.
  - Combined penalty stacking (`0.5 * 0.75 = 0.375`).
  - `Fist Boxer` `3x` multiplier against undead/spirits and `silver` flag verification.

## Manual Verification Checklist
1. Open Creative Tab `Nocturna`: verify all 12 weapons appear grouped by `Universal` and `Hunter-Exclusive` with `Iron` and `Silver` variants.
2. Hover over weapons: verify color-coded tooltips (Category, Style, Silver 2x, Spiritbreaker 3x).
3. Attack a mob in Survival with a `HUNTER_EXCLUSIVE` weapon: verify 50% damage and red action-bar warning.
4. Hold a `TWO_HANDED` weapon with a Shield in offhand: verify `-25%` damage.
5. Test `Nodachi` (+0.5 reach & bleed), `Double-Headed Axe` (2-block cleave), `War Hammer` (slam knockback), and `Fist Boxer` (3x vs. Zombies/Skeletons/Vex).
6. Summon `Hunter`, `Master Hunter`, and `Camp Leader`: verify they spawn with the new silver weapons.
