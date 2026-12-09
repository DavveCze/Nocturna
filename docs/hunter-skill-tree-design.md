# Hunter skill-tree design (v2, 6-tier paths)

Status: proposed target design for Phase 22B+, not implemented functionality. Supersedes the first 52-node draft; that draft's remaining nodes are kept in the backlog below. docs/hunter.drawio is preserved unchanged as an archive: Page-1 = Hunter roles/structure, Page-2 = its translation into a skill tree, Page-3 = old Werewolf tree.

## Why v2

The Phase 22A analysis verified the live Werewolf baseline: 31 registered abilities (3 innate at 0 SP + 28 purchasable: Attack 8, Defense 8, Support 12), 6 purchasable tiers per path, cost curve 1-2-2-3-3-5 = 16 SP per full path, level cap 10, 34 SP from levelling. A player can complete two full paths (32 SP), never three. The v1 Hunter draft had 7-10 tier paths and could not be completed within that budget. v2 adopts Option A: every path is 6 tiers on the Werewolf curve. Verify quest SP rewards against ProgressionMath/QuestService before fixing the budget (analysis reports 0; an older note suggested otherwise).

## Identity

Hunter is a trained human archetype, not a transformation. Strength comes from preparation, equipment mastery and protection. Supernatural identity does not imply hostility. Becoming (0 SP, outside the ability count) grants the Hunter identity, contract access and basic knife/crossbow recipes. Innate 0-SP core nodes (Werewolf has 3) are TBD. NPC Hunters (HunterEntity, MasterHunterEntity, CampLeaderEntity, hunter_camp, hunter_village) already exist; hiring is a separate feature, not a prerequisite.

## Decisions

- Hunter is mutually exclusive with supernatural archetypes. Behavior on archetype exit, respec and death must be defined in 22B.1 and covered by tests.
- Active abilities reuse the existing cycling/selection rules (AbilitySelectionRules); no new slot system in 22B.
- Defender (ally protection) is deferred until ally eligibility is designed (owner, team, owned/hired NPCs).
- Numbers below are proposals, not approved balance. Cost is by tier: T1=1, T2=2, T3=2, T4=3, T5=3, T6=5.

## Path rules

Each tree has two common nodes (T1-T2), then mutually exclusive specializations of four nodes (T3-T6). Exclusive groups follow the Werewolf pattern. One full path = 16 SP; 34 SP allows two full paths plus 2 SP.

## Attack (14 purchasable)

| ID | Tier | SP | Name | Parent | Type | Proposed effect |
|---|---|---|---|---|---|---|
| A01 | 1 | 1 | Weapon Coatings | Becoming | Passive | Finite-hit silver/garlic coatings. Material vulnerability only; no automatic species-wide aggression. |
| A02 | 2 | 2 | Hunter Arms | A01 | Passive | Advanced knife/crossbow handling; modest equipment-specific bonus. |
| A03 | 3 | 2 | Heavy Weapons | A02 | Passive | Heavy-weapon handling; slow deliberate attacks. Group: attack_heavy. |
| A04 | 4 | 3 | Weighted Strike | A03 | Passive | Bonus on fully charged heavy attacks only. |
| A05 | 5 | 3 | Bombahawk | A04 | Active | Consumed contact-explosive throwable; terrain damage off by default. |
| A06 | 6 | 5 | Berserk | A05 | Active | Capstone: short offensive window with hunger/exhaustion cost and long cooldown. |
| A07 | 3 | 2 | Light Weapons | A02 | Passive | Precision knife handling, finite-use throwing knives. Group: attack_light. |
| A08 | 4 | 3 | Backstab | A07 | Passive | Server-validated positional bonus; capped opener included. |
| A09 | 5 | 3 | Hunter Cloak | A08 | Active | Temporary partial concealment; no guaranteed invisibility. |
| A10 | 6 | 5 | Decoy | A09 | Active | Capstone: short-lived lure with explicit AI rules; no player forcing, no farming. |
| A11 | 3 | 2 | Crossbow Handling | A02 | Passive | Faster projectiles; no free reload. Group: attack_marksman. |
| A12 | 4 | 3 | Measured Shot | A11 | Passive | Distance bonus with min/max range, hard cap, plus deliberate scope zoom. |
| A13 | 5 | 3 | Marker | A12 | Active | Timed mark on a valid hit; defined team/visibility policy. |
| A14 | 6 | 5 | Piercing Shot | A13 | Active | Capstone: controlled piercing shot. |

## Defense (10 purchasable)

| ID | Tier | SP | Name | Parent | Type | Proposed effect |
|---|---|---|---|---|---|---|
| D01 | 1 | 1 | Conditioning | Becoming | Passive | Modest human endurance bonus. |
| D02 | 2 | 2 | Poison Tolerance | D01 | Passive | Partial poison reduction under an explicit stacking rule. |
| D03 | 3 | 2 | Tough | D02 | Passive | Capped, equipment-dependent armor bonus. Group: defense_tank. |
| D04 | 4 | 3 | Blast Padding | D03 | Passive | Reduced explosion damage, own explosives included; never immunity. |
| D05 | 5 | 3 | Braced Stance | D04 | Passive | Knockback reduction while bracing, with mobility cost. |
| D06 | 6 | 5 | Iron Will | D05 | Active | Capstone: short strong personal defense; not invulnerability. |
| D07 | 3 | 2 | Watchful Guard | D02 | Passive | Threat awareness for eligible allies. Group: defense_defender. DEFERRED. |
| D08 | 4 | 3 | Covering Guard | D07 | Passive | Short ranged protection for a selected eligible ally. DEFERRED. |
| D09 | 5 | 3 | Interpose | D08 | Passive | Bounded damage interception; no recursive transfer. DEFERRED. |
| D10 | 6 | 5 | Sanctuary | D09 | Active | Capstone: temporary bounded group protection. DEFERRED. |

## Support (10 purchasable)

| ID | Tier | SP | Name | Parent | Type | Proposed effect |
|---|---|---|---|---|---|---|
| S01 | 1 | 1 | Field Preparation | Becoming | Passive | Basic specialist crafting and deployment info; no free consumables. |
| S02 | 2 | 2 | Efficient Supplies | S01 | Passive | Limited supply efficiency. Does not duplicate A01. |
| S03 | 3 | 2 | Transformation Sensor | S02 | Passive | Redstone sensor for nearby active transformations. Group: support_trapper. |
| S04 | 4 | 3 | Mines | S03 | Active | Owned mines with arming delay, trigger filters, caps. |
| S05 | 5 | 3 | Gas Trap | S04 | Active | Brief blindness/slowness area; no stun chain. |
| S06 | 6 | 5 | Bane Trap | S05 | Active | Capstone: temporary bounded reduction of archetype-granted combat bonuses. No archetype loss, form collapse or blanket ability lock. |
| S07 | 3 | 2 | Efficient Brewing | S02 | Passive | Faster specialist preparation. Group: support_alchemist. |
| S08 | 4 | 3 | Antidotes | S07 | Passive | Targeted treatment with cost/cooldown. |
| S09 | 5 | 3 | Field Triage | S08 | Active | Limited restorative consumable (BandageItem exists as a base). |
| S10 | 6 | 5 | Master Brew | S09 | Active | Capstone: costly support mixture with bounded targets/radius/duration. |

Bane is a new effect proposal, not recovered from the archive. Implement it only after a shared archetype-modifier contract exists.

## Backlog (from the v1 draft, not in scope for 22B)

Shared ANY-parent nodes (Charge, Climber, Exploit Weakness, Veteran Composure, Smoke and Knock Bombs, Controlled Demolitions), Field Maintenance, Opening Strike as a separate node, Last Reserve, Reinforced Gear, Hold the Line, Rally, Concealed Deployment, Camouflage Construction, Refined Mixtures, Bane Mixture. If added later, validate them against ParentRequirement.ANY and exclusion logic.

## Content already in the repo

Hunter NPCs and structures, DaggerItem/ThrownDaggerEntity, silver weapons, heavy weapons, BandageItem, SilverCombatRules. Missing: coatings, mines, traps, cloak, decoy, crossbow marker/pierce mechanics, Bombahawk, Bane.

## 22B order

First slice: Attack/Heavy, Defense/Tank, Support/Alchemist (cheapest on existing content, no ally targeting). Trapper, Light, Marksman and Defender follow in 22C+.

22B.1 Hunter identity, Becoming and non-transformation archetype state (HunterSkills skeleton, TransformationManager, /nocturna command, XP/contract hook replacing the Werewolf-only kill XP in CommonPlayerEvents). 22B.2 Attack core and coatings. 22B.3 Defense and Support cores with modifier cleanup on death/respec/archetype exit. 22B.4 One full specialization with unlock/exclusion tests. 22B.5 Codex, first contract quest, regression and multiplayer tests.

## Acceptance rules

- Preserve all Werewolf IDs, saves, modifiers and behavior.
- Every active ability has a server-authoritative cooldown, duration, range and interruption policy before coding.
- Damage bonuses resolve in one documented, capped order; no exponential stacking.
- Deployables need ownership, per-player caps, arming delay, expiry, safe unload/reload and disarming.
- Never leave orphan attribute modifiers after respec, death or archetype exit.
- Open: innate core nodes, exact numbers, respec policy, ally eligibility for Defender.
