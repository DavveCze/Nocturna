package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.combat.SilverCombatRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WerewolfCombatBalanceTest {

    private static double applyArmor(double damage, double armor, double toughness) {
        double effectiveArmor = Math.min(20.0, Math.max(armor / 5.0, armor - (4.0 * damage) / (toughness + 8.0)));
        return damage * (1.0 - effectiveArmor / 25.0);
    }

    private static double applyProtIV(double damage) {
        return damage * (1.0 - 0.64);
    }

    @Test
    void testCalculatePassiveBonusesHumanForm() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .unlockAbility(WerewolfSkills.STRENGTH_3)
                .unlockAbility(WerewolfSkills.ARMOR_3);

        SkillService.PassiveBonuses bonuses = SkillService.calculatePassiveBonuses(NocturnaConstants.FORM_HUMAN, prog);
        assertEquals(1.5, bonuses.attackDamage(), 1e-6);
        assertEquals(0.0, bonuses.armor(), 1e-6);
        assertEquals(0.0, bonuses.armorToughness(), 1e-6);
    }

    @Test
    void testCalculatePassiveBonusesWolfForm() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .unlockAbility(WerewolfSkills.STRENGTH_2)
                .unlockAbility(WerewolfSkills.ARMOR_2);

        SkillService.PassiveBonuses bonuses = SkillService.calculatePassiveBonuses(NocturnaConstants.FORM_WEREWOLF_WOLF, prog);
        assertEquals(2.0, bonuses.attackDamage(), 1e-6);
        assertEquals(0.0, bonuses.armor(), 1e-6);
        assertEquals(2.0, bonuses.armorToughness(), 1e-6);
    }

    @Test
    void testCalculatePassiveBonusesDireFormMaxed() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .unlockAbility(WerewolfSkills.STRENGTH_3)
                .unlockAbility(WerewolfSkills.ARMOR_3);

        SkillService.PassiveBonuses bonuses = SkillService.calculatePassiveBonuses(NocturnaConstants.FORM_WEREWOLF_DIRE, prog);
        assertEquals(4.0, bonuses.attackDamage(), 1e-6);
        assertEquals(9.0, bonuses.armor(), 1e-6);
        assertEquals(8.0, bonuses.armorToughness(), 1e-6);
    }

    @Test
    void testCombatBalanceSimulationSanity() {
        PlayerProgression maxed = PlayerProgression.DEFAULT
                .unlockAbility(WerewolfSkills.STRENGTH_3)
                .unlockAbility(WerewolfSkills.ARMOR_3);
        SkillService.PassiveBonuses direPassives =
                SkillService.calculatePassiveBonuses(NocturnaConstants.FORM_WEREWOLF_DIRE, maxed);

        double baseDireHp = 20.0 + NocturnaConstants.DIRE_FORM_HEALTH_BONUS;
        double direArmor = NocturnaConstants.DIRE_FORM_ARMOR_BONUS + direPassives.armor();
        double direToughness = direPassives.armorToughness();
        double baseDireDamage = 1.0 + NocturnaConstants.DIRE_FORM_DAMAGE_BONUS + direPassives.attackDamage();
        double direRegenPerSec = 1.0; // Regeneration III: 2.0 HP every 2s

        StringBuilder report = new StringBuilder();
        report.append("\n=== WEREWOLF COMBAT BALANCE SIMULATION ===\n");
        report.append(String.format("%-42s | %-10s | %-10s | %-12s%n", "Matchup", "TTK Dire", "TTK Enemy", "Winner"));
        report.append("-".repeat(82)).append("\n");

        // --- NORMAL NIGHT ---
        // 1. Dire vs Iron Golem (100 HP, 18.25 avg dmg/hit @ 1.0 hit/s)
        double golemNetDps = applyArmor(18.25, direArmor, direToughness) - direRegenPerSec;
        double ttkDireByGolem = baseDireHp / golemNetDps;
        double ttkGolemByDire = 100.0 / (baseDireDamage * 2.0);
        report.append(String.format("%-42s | %8.2fs | %8.2fs | %-12s%n",
                "[Night] Dire vs Iron Golem", ttkDireByGolem, ttkGolemByDire,
                ttkGolemByDire < ttkDireByGolem ? "Dire" : "Golem"));
        assertTrue(ttkGolemByDire < ttkDireByGolem, "Maxed Dire must defeat Iron Golem without kiting");

        // 2. Dire vs Full Netherite Prot IV + Sharpness V (11 dmg @ 1.6 hits/s)
        double nethNetDps = applyArmor(11.0, direArmor, direToughness) * 1.6 - direRegenPerSec;
        double ttkDireByNeth = baseDireHp / nethNetDps;
        double direDmgToNeth = applyProtIV(applyArmor(baseDireDamage, 20.0, 12.0));
        double ttkNethByDire = 20.0 / (direDmgToNeth * 2.0);
        report.append(String.format("%-42s | %8.2fs | %8.2fs | %-12s%n",
                "[Night] Dire vs Neth Prot IV + Sharp V", ttkDireByNeth, ttkNethByDire,
                ttkNethByDire < ttkDireByNeth ? "Dire" : "Player"));
        assertTrue(ttkNethByDire < ttkDireByNeth, "Maxed Dire must have the advantage over Full Netherite Prot IV + Sharp V");

        // 3. Dire vs Full Netherite Prot IV + Silver Sword (6.0 base * 2.5 = 15 raw @ 1.6 hits/s + 1.0 Bleeding DPS)
        double silverRaw = SilverCombatRules.applySilverWeakness(6.0F, true, true);
        double silverNetDps = applyArmor(silverRaw, direArmor, direToughness) * 1.6 + 1.0 - direRegenPerSec;
        double ttkDireBySilver = baseDireHp / silverNetDps;
        report.append(String.format("%-42s | %8.2fs | %8.2fs | %-12s%n",
                "[Night] Dire vs Neth Prot IV + Silver", ttkDireBySilver, ttkNethByDire,
                ttkDireBySilver < ttkNethByDire ? "Silver" : "Dire"));
        assertTrue(ttkDireBySilver < ttkNethByDire, "Silver weaponry must counter maxed Dire Form");

        // --- FULL MOON APEX (+20% HP, +30% Damage) ---
        double fullMoonDireHp = baseDireHp * (1.0 + NocturnaConstants.LUNAR_FULL_MOON_HEALTH_BONUS);
        double fullMoonDireDamage = baseDireDamage * (1.0 + NocturnaConstants.LUNAR_FULL_MOON_DAMAGE_BONUS);

        double fmDireDmgToNeth = applyProtIV(applyArmor(fullMoonDireDamage, 20.0, 12.0));
        double ttkNethByFmDire = 20.0 / (fmDireDmgToNeth * 2.0);
        double ttkFmDireByNeth = fullMoonDireHp / nethNetDps;
        report.append(String.format("%-42s | %8.2fs | %8.2fs | %-12s%n",
                "[Full Moon] Dire vs Neth Prot IV + Sharp V", ttkFmDireByNeth, ttkNethByFmDire,
                ttkNethByFmDire < ttkFmDireByNeth ? "Dire" : "Player"));
        assertTrue(ttkNethByFmDire < ttkFmDireByNeth, "Full Moon Dire must clearly dominate Netherite Prot IV + Sharp V");

        // Full Moon vs Silver Sword (plain 6.0 base -> if Dire wins, upgrade Silver to Sharpness V: 6.0 + 3.0 = 9.0 base)
        double ttkFmDireByPlainSilver = fullMoonDireHp / silverNetDps;
        boolean plainSilverLoses = ttkNethByFmDire < ttkFmDireByPlainSilver;
        double silverSharpVRaw = SilverCombatRules.applySilverWeakness(9.0F, true, true); // 9.0 * 2.5 = 22.5
        double silverSharpVNetDps = applyArmor(silverSharpVRaw, direArmor, direToughness) * 1.6 + 1.0 - direRegenPerSec;
        double ttkFmDireBySilverSharpV = fullMoonDireHp / silverSharpVNetDps;

        report.append(String.format("%-42s | %8.2fs | %8.2fs | %-12s%n",
                "[Full Moon] Dire vs Silver (Plain)", ttkFmDireByPlainSilver, ttkNethByFmDire,
                ttkFmDireByPlainSilver < ttkNethByFmDire ? "Silver" : "Dire"));
        if (plainSilverLoses) {
            report.append(String.format("%-42s | %8.2fs | %8.2fs | %-12s%n",
                    "[Full Moon] Dire vs Silver (Sharp V)", ttkFmDireBySilverSharpV, ttkNethByFmDire,
                    ttkFmDireBySilverSharpV < ttkNethByFmDire ? "Silver" : "Dire"));
            assertTrue(ttkFmDireBySilverSharpV < ttkNethByFmDire,
                    "Silver Sword with Sharpness V must counter Full Moon Dire Form");
        }
        report.append("==========================================\n");
        System.out.println(report);
    }
}
