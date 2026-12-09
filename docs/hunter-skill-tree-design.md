# Hunter skill-tree design

Status: proposed target design for Phase 22B+, not implemented functionality. Phase 22A remains an infrastructure-only refactor. This document elaborates Page-2 of docs/hunter.drawio; Page-1 describes the intended roles, Page-2 translates them into progression. The original diagram is preserved as an archive. This document is the proposed detailed supplement, not a claim that the archive has been edited.

## Sources and interpretation

Sources: docs/hunter.drawio Page-1 and Page-2; transformation.txt supplied by the project owner in conversation. The latter describes Hunters as village protectors and hireable mercenaries, with equipment, traps and modest physical/poison resistance. It also permits peaceful coexistence with vampires. Its old technical implementation notes are not requirements.

Archive-derived: coatings, knife/crossbow crafting, Heavy/Light/Range, Charge, climbing, cloak, backstab, opening strike, decoy, Bombahawk, Berserk, Tank/Defender, Tough, transformation sensors, mines, camouflage, gas traps, smoke/knock/fire/poison bombs, faster brewing, Bane potion/trap, cheaper repairs and blast resistance. New design proposals: explicit prerequisites, allocation policy, finite defensive windows, ally-safe deployment, triage, antidote progression and the named capstones below. Names and effects of new proposals are not historical facts. The archive names Bane but does not define its effect. Neither an archived texture nor an extract/syringe model establishes a gameplay requirement.

## Identity and shared rules

Hunter is a trained human archetype, not a supernatural transformation. Its advantage is preparation, equipment mastery and protection, not permanent supernatural statistics. Do not equate supernatural identity with hostility; reputation and actual aggression must remain distinct. All three top-level trees can be developed. Choices inside their specializations are exclusive: Heavy OR Light OR Marksman; Tank OR Defender; Trapper OR Alchemist. This is a proposed allocation policy, to be checked against the current Werewolf progression before implementation. Cross-tree choices are independent. Shared later nodes use ANY parents where explicitly stated. No hidden AND prerequisite across mutually exclusive paths.

Basic civilian use of ordinary equipment remains available. Hunter unlocks specialist recipes, advanced handling or stronger controlled interactions; define craft/use restrictions consistently for multiplayer trading. Becoming unlocks the Hunter identity, contract access and basic knife/crossbow recipes, outside the purchased ability count. A first contract must be possible without late-game crafting. Hiring NPC Hunters is a separate future feature, not a prerequisite for this playable archetype.

There are 52 proposed purchasable abilities: Attack 20, Defense 16, Support 16. Headers, specialization labels, quests, recipes granted by Becoming and explanatory notes are not extra abilities. These are design nodes, not a commitment to implement all of them in the first playable release. Costs, level gates and total obtainable points remain TBD: audit the live Werewolf catalog and progression budget before assigning costs. A build must reach the end of one specialization without buying all trees; it must not buy every mutually exclusive specialization. Do not infer the live Werewolf ability count from diagram cells or stale summaries.

## Attack: 20 abilities

Common chain: A01 -> A02. Then choose Heavy, Light or Marksman.

| ID | Name | Parent | Proposed effect |
|---|---|---|---|
| A01 | Weapon Coatings | Becoming | Apply finite-hit silver/garlic coatings. Material vulnerabilities determine effects, not automatic species-wide aggression. No double application with Support. |
| A02 | Hunter Arms | A01 | Advanced knife and crossbow handling. Modest equipment-specific benefit rather than universal damage. Becoming already supplies basic recipes. |
| A03 | Heavy Weapons | A02; choose Heavy | Specialist heavy-weapon recipes and handling. Slow deliberate attacks; no attack-speed bypass. |
| A04 | Weighted Strike | A03 | Bonus on fully charged heavy attacks; no bonus to fast weapons. |
| A05 | Field Maintenance | A04 | Reduced repair material cost with a minimum nonzero cost; no infinite repair loop. |
| A06 | Bombahawk | A05 | Craft/use a consumed contact-explosive throwing weapon; terrain damage off by default. |
| A07 | Berserk | A06 | Heavy capstone: short offensive window with exhaustion/hunger tradeoff and substantial cooldown. Not permanent Strength II. |
| A08 | Light Weapons | A02; choose Light | Precision knife handling and finite-use throwing knives. Throwing does not also trigger melee backstab. |
| A09 | Hunter Cloak | A08 | Craft a cloak and activate temporary partial concealment. No invulnerability or guaranteed invisibility to AI/players. |
| A10 | Backstab | A09 | Positional knife bonus using server-validated facing/range. |
| A11 | Opening Strike | A10 | Limited opener against a target; resets only after disengagement. Combined multiplier is capped, not unrestricted multiplicative stacking. |
| A12 | Decoy | A11 | Light capstone: short-lived visible lure. Explicit AI distraction rules; no forced player targeting and no loot/XP farming. |
| A13 | Crossbow Handling | A02; choose Marksman | Faster projectile travel, not free reload or unlimited ammunition. |
| A14 | Measured Shot | A13 | Distance-based bonus with minimum/maximum range and a hard damage cap. |
| A15 | Makeshift Scope | A14 | Deliberate aim/zoom; respects client settings and leaves counterplay. |
| A16 | Marker | A15 | Timed mark on a valid hit; explicit visibility/team policy. |
| A17 | Piercing Shot | A16 | Marksman capstone: controlled piercing shot compatible with, but not duplicating, relevant enchantment rules. |
| A18 | Charge | ANY A04/A10 | Shared melee active: short committed dash; one bounded empowered hit, collision checks and cooldown. No critical-hit multiplication chain. |
| A19 | Climber | ANY A10/A16 | Shared Light/Marksman utility: limited climbing on defined wooden surfaces, not arbitrary flight. |
| A20 | Exploit Weakness | ANY A07/A12/A17 | Equipment-specific payoff against an exposed/marked target. Bounded bonus with an internal cooldown; not a fourth active burst multiplier. |

## Defense: 16 abilities

Common chain: D01 -> D02 -> D03. Choose Tank or Defender. A completed specialization permits D16.

| ID | Name | Parent | Proposed effect |
|---|---|---|---|
| D01 | Conditioning | Becoming | Modest human endurance bonus; avoid unconditional permanent Resistance I. |
| D02 | Poison Tolerance | D01 | Partial reduction of poison duration/effect under an explicit stacking rule; not universal immunity. |
| D03 | Combat Footwork | D02 | Small sprint/endurance handling benefit; no supernatural base speed. |
| D04 | Tough | D03; choose Tank | Equipment-dependent armor benefit with a cap, not unrestricted +25% scaling across all armor. |
| D05 | Blast Padding | D04 | Reduced explosion damage, including own explosives; never complete immunity. |
| D06 | Braced Stance | D05 | Reduced knockback while deliberately bracing, with a mobility tradeoff. |
| D07 | Reinforced Gear | D06 | Reduced armor durability loss within a cap; cannot repair equipment for free. |
| D08 | Last Reserve | D07 | Emergency low-health defense with a long cooldown; no repeated threshold toggling. |
| D09 | Iron Will | D08 | Tank capstone: short strong personal defense/knockback resistance, not invulnerability. |
| D10 | Watchful Guard | D03; choose Defender | Detect nearby combat threats to explicitly eligible allies; no permanent wall vision. |
| D11 | Covering Guard | D10 | Short, range-limited protection for a selected eligible ally. |
| D12 | Interpose | D11 | Intercept a bounded portion of an ally's damage; cannot recursively transfer damage between defenders. |
| D13 | Hold the Line | D12 | Small positional defense zone while the Hunter stays nearby; ends on disengagement. |
| D14 | Rally | D13 | Brief escape/survival assistance for allies; does not stack indefinitely with other Hunters. |
| D15 | Sanctuary | D14 | Defender capstone: temporary bounded group protection. Not a species-repelling wall or guaranteed mob taunt. |
| D16 | Veteran Composure | ANY D09/D15 | Reduced interruption/control duration under a defined floor. No universal immunity and no offensive damage bonus. |

Defender eligibility must be explicit: team/consent for players, ownership or supported village relationship for NPCs. Never protect arbitrary hostile entities. Taunt against players is not part of this design. An exploding chestplate is deferred: it conflicts with the protector role and needs separate griefing/durability rules.

## Support: 16 abilities

Common chain: S01 -> S02. Choose Trapper or Alchemist. S15/S16 form shared tactical progression.

| ID | Name | Parent | Proposed effect |
|---|---|---|---|
| S01 | Field Preparation | Becoming | Basic specialist crafting, tool recovery and deployment information. No free consumable generation. |
| S02 | Efficient Supplies | S01 | Limited improvement to supply preparation/yield. Weapon coating access remains A01; do not sell the same unlock twice. |
| S03 | Transformation Sensor | S02; choose Trapper | Redstone sensor for nearby active transformations, not an all-seeing detector of hidden archetype identity. |
| S04 | Mines | S03 | Limited owned mines with arming delay and explicit trigger filters. |
| S05 | Concealed Deployment | S04 | Less conspicuous mines with discoverable/disarmable counterplay; never client-only invisible hazards. |
| S06 | Camouflage Construction | S05 | Limited owner-tracked camouflage blocks; placement, collision and protection rules require dedicated review. |
| S07 | Gas Trap | S06 | Brief blindness/slowness area; no unbounded stun chain. |
| S08 | Bane Trap | S07 | Trapper capstone. Proposed Bane: temporary bounded reduction of archetype-granted combat bonuses. No forced archetype loss, quest reset, involuntary form collapse or blanket ability lock. |
| S09 | Efficient Brewing | S02; choose Alchemist | Faster specialist preparation with existing ingredients; no arbitrary bypass of unrelated Vanilla recipes. |
| S10 | Antidotes | S09 | Craft targeted treatment; costs and cooldown prevent permanent universal cleanse. |
| S11 | Field Triage | S10 | Limited restorative consumable for self/eligible allies, with combat-use limits. |
| S12 | Refined Mixtures | S11 | Improve one bounded property of specialist mixtures; not all duration, radius and strength simultaneously. |
| S13 | Bane Mixture | S12 | Consumable application of the same Bane contract as S08. Shared resistance window prevents chain suppression. |
| S14 | Master Brew | S13 | Alchemist capstone: costly group support mixture with limited target/radius/duration budget. |
| S15 | Smoke and Knock Bombs | ANY S04/S10 | Shared nonlethal tactical recipes; escape/control with bounded visibility/knockback and ally-safe handling. |
| S16 | Controlled Demolitions | S15 | Fire/poison specialist explosives and safer allied deployment. Consumes materials; no terrain destruction by default, full ownership and entity filters. |

Bane is a new effect proposal, not a recovered archive specification. Implement only after a common archetype modifier contract exists; never remove arbitrary unrelated modifiers or penalize ordinary players for having no archetype bonuses. Syringes, blood extraction and mountain-ash barriers are deferred until their role is designed, not inferred from asset filenames.

## Balance, multiplayer and implementation acceptance

- One Heavy/Light/Marksman, one Tank/Defender and one Trapper/Alchemist path per build. A18/A19/A20/D16/S15 must use the listed ANY rule. Nodes must stay reachable after exclusivity filtering.
- Each active ability has a server-authoritative resource, cooldown, duration, target/range and interruption policy before coding. Define active-slot limits before allowing multiple capstones.
- Resolve coating, mark, opener, critical, distance and weakness bonuses in a documented order with caps; no exponential damage stack.
- Define whether temporary effects snapshot or re-evaluate archetype/form state. Remove Hunter-owned modifiers on respec/archetype exit/death as appropriate; never leave orphan buffs.
- Persistent deployments need ownership, per-player/world caps, unload/reload behavior, expiry, safe disarming and protection-mod hooks where supported. No free drops, duplicated ammunition or permanent leaked entities.
- NPCs and players do not need identical implementations, but share effect definitions where meaningful. Do not infer NPC Hunter functionality from the archive; audit the live repo separately.
- Test positive and negative unlock paths, branch exclusion, ANY reachability, reconnect, death, respec, archetype transitions, team filters, duplicate effects and multiplayer abuse. Preserve Werewolf IDs, saves, modifiers and behavior.
- Before claiming parity, enumerate the actual Werewolf ability registry, excluding headers/notes, and compare depth, meaningful mechanics and viable builds. This proposal has 52 concrete nodes but makes no unverified assertion about the current Werewolf count.

## Delivery sequence

22A: generic registry/validation/UI dispatch with Werewolf regression coverage; no Hunter mechanics bundled into the refactor.
22B: Becoming, a first contract and a small playable end-to-end slice, using this document as a target rather than promising all nodes immediately.
22C+: complete chosen specialization paths and their tests, then remaining paths. Recipe, combat, deployment and support services should be reusable; do not clone SkillService per archetype.

Open decisions before implementation: live skill-point budget/costs, active slots, exact respec policy, Hunter membership versus supernatural archetype exclusivity, ally eligibility and precise numeric balance. No historical number is automatically approved balance.
