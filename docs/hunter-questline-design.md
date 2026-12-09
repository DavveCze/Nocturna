# Hunter Questline Design

Status: Becoming + Core (5 quests, 5 SP) implemented in Phase 22B.2 (`HunterQuests.java`, commit `3cc0235`). Karma branches and Endgame (10 SP) are planned for Phase 22B.5.

## SP Budget Parity with Werewolf

| Source | Werewolf (Live) | Hunter (Target) |
|---|---:|---:|
| Levelling (L1–L10, 8,500 XP) | 34 SP | 34 SP |
| Becoming (2 quests) | 2 SP (75 XP) | 2 SP (75 XP) |
| Core (3 quests) | 3 SP (275 XP) | 3 SP (275 XP) |
| Karma branch (1 of 3 branches, 3 quests) | 3 SP (470–500 XP) | 3 SP (470–500 XP) |
| Endgame (5 quests) | 7 SP (1,350 XP) | 7 SP (1,350 XP) |
| **Total (1 playthrough)** | **49 SP** | **49 SP** |

Three full 6-tier paths in `docs/hunter-skill-tree-design.md` cost `3 × 16 = 48 SP`, leaving 1 SP margin at Level 10.

## 1. Becoming (Implemented — 2 SP, 75 XP)

Vanilla players (`!hasArchetype()`) enter the Hunter path without commands. Existing Werewolves (or other supernatural archetypes) are never converted.

| ID | Prerequisites | Target | XP | SP | Trigger / Objective |
|---|---|---:|---:|---:|---|
| `nocturna:call_of_the_order` | None | 1 | 25 | 1 | Interact with `CampLeaderEntity` or discover `hunter_camp` / `hunter_village` as a Vanilla player. |
| `nocturna:hunters_oath` | `call_of_the_order` | 1 | 50 | 1 | Defeat a hostile monster at night using a dagger or crossbow as a Vanilla player. Grants `ARCHETYPE_HUNTER` via `TransformationManager.setArchetype`. |

## 2. Core (Implemented — 3 SP, 275 XP)

Teaches Hunter equipment, nighttime combat, and contract work.

| ID | Prerequisites | Target | XP | SP | Trigger / Objective |
|---|---|---:|---:|---:|---|
| `nocturna:silver_and_steel` | `hunters_oath` | 1 | 75 | 1 | Defeat a hostile or supernatural threat with a silver weapon or dagger. |
| `nocturna:village_watch` | `silver_and_steel` | 5 | 100 | 1 | Defeat 5 hostile monsters at night. |
| `nocturna:first_contract` | `village_watch` | 1 | 100 | 1 | Complete the first contract interaction with `MasterHunterEntity`. |

## 3. Karma Branches (Planned for 22B.5 — 3 SP per branch, ~470–500 XP)

Mutually exclusive alignment paths mirroring Werewolf's Good / Neutral / Evil split. Hunters are not forced into blind hostility toward all supernatural beings (`transformation.txt`).

### Protector (`KarmaAlignment.GOOD`)
Focus: defending villages, protecting allies, and restraint.
1. `nocturna:shield_of_the_village` (`1 SP`, `150 XP`): Defend villagers or defeat night raiders near a village.
2. `nocturna:field_medic` (`1 SP`, `150 XP`): Use `BandageItem` / restorative supplies in combat or to aid allies.
3. `nocturna:sworn_guardian` (`1 SP`, `200 XP`): Complete a high-risk village defense contract without harming peaceful entities.

### Mercenary (`KarmaAlignment.NEUTRAL`)
Focus: pragmatism, contracts, and balanced hunting.
1. `nocturna:coin_and_steel` (`1 SP`, `120 XP`): Complete a bounty contract for `MasterHunterEntity`.
2. `nocturna:tools_of_the_trade` (`1 SP`, `150 XP`): Defeat threats using coated or specialist Hunter weaponry.
3. `nocturna:seasoned_blade` (`1 SP`, `200 XP`): Complete a chain of mixed contracts across multiple nights.

### Inquisitor (`KarmaAlignment.EVIL`)
Focus: relentless purge of supernatural threats regardless of diplomacy.
1. `nocturna:no_mercy` (`1 SP`, `150 XP`): Hunt down supernatural or elite nocturnal targets aggressively.
2. `nocturna:silver_purge` (`1 SP`, `150 XP`): Defeat multiple supernatural threats using silver weaponry.
3. `nocturna:bane_of_the_night` (`1 SP`, `200 XP`): Eliminate a major supernatural target on a hunt.

## 4. Endgame (Planned for 22B.5 — 7 SP, 1,350 XP)

Requires completing any one Karma branch capstone (`PrerequisiteMode.ANY`).

| ID | Prerequisites | Target | XP | SP | Planned Objective |
|---|---|---:|---:|---:|---|
| `nocturna:heavy_armament` | ANY Karma capstone | 1 | 200 | 1 | Craft or wield a specialist Hunter weapon tier. |
| `nocturna:shadow_stalker` | `heavy_armament` | 5 | 200 | 1 | Complete nighttime hunts while taking minimal damage / using Hunter tactics. |
| `nocturna:elite_contract` | `shadow_stalker` | 1 | 250 | 1 | Defeat an elite supernatural threat (e.g., `WildWerewolfEntity`). |
| `nocturna:master_of_the_order` | `elite_contract` | 3 | 300 | 2 | Complete a series of master contracts for `MasterHunterEntity`. |
| `nocturna:bulwark_against_the_night` | `master_of_the_order` | 1 | 400 | 2 | Final Hunter Order trial. |

## Implementation Notes

- All quest IDs live under `nocturna:` namespace and are registered via `QuestService.registerArchetypeQuests(NocturnaConstants.ARCHETYPE_HUNTER, ALL)`.
- Repeat completion must never award duplicate SP (`skillPointsAwarded = 0` on repeat).
- Add corresponding Codex pages in `CodexPageRegistry` alongside Phase 22B.5.
