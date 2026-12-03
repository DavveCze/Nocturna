package cz.wolfyr.nocturna.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatAttackContextTest {

    @Test
    void activeOuterContextOverrideRestorationAndFullCleanup() {
        Object attacker = new Object();

        assertNull(CombatAttackContext.currentForKey(attacker));
        assertTrue(CombatAttackContext.isStackEmptyForTest());

        try (var outer = CombatAttackContext.pushForKey(
                CombatAttackContext.AttackKind.OFFHAND_DAGGER, attacker, null, null, true)) {
            CombatAttackContext.Entry activeOuter = CombatAttackContext.currentForKey(attacker);
            assertNotNull(activeOuter);
            assertEquals(CombatAttackContext.AttackKind.OFFHAND_DAGGER, activeOuter.kind());
            assertTrue(activeOuter.silverAlreadyApplied());

            try (var inner = CombatAttackContext.pushForKey(
                    CombatAttackContext.AttackKind.CLEAVE, attacker, null, null, false)) {
                CombatAttackContext.Entry activeInner = CombatAttackContext.currentForKey(attacker);
                assertNotNull(activeInner);
                assertEquals(CombatAttackContext.AttackKind.CLEAVE, activeInner.kind());
                assertFalse(activeInner.silverAlreadyApplied());
            }

            CombatAttackContext.Entry restoredOuter = CombatAttackContext.currentForKey(attacker);
            assertNotNull(restoredOuter);
            assertEquals(CombatAttackContext.AttackKind.OFFHAND_DAGGER, restoredOuter.kind());
            assertTrue(restoredOuter.silverAlreadyApplied());
        }

        assertNull(CombatAttackContext.currentForKey(attacker));
        assertTrue(CombatAttackContext.isStackEmptyForTest());
    }

    @Test
    void cleanupOnExceptionLeavesNoStaleContext() {
        Object attacker = new Object();

        assertThrows(IllegalStateException.class, () -> {
            try (var outer = CombatAttackContext.pushForKey(
                    CombatAttackContext.AttackKind.OFFHAND_DAGGER, attacker, null, null, true)) {
                assertNotNull(CombatAttackContext.currentForKey(attacker));
                try (var inner = CombatAttackContext.pushForKey(
                        CombatAttackContext.AttackKind.CLEAVE, attacker, null, null, false)) {
                    assertNotNull(CombatAttackContext.currentForKey(attacker));
                    throw new IllegalStateException("simulated failure");
                }
            }
        });

        assertNull(CombatAttackContext.currentForKey(attacker));
        assertTrue(CombatAttackContext.isStackEmptyForTest());
    }

    @Test
    void contextIsIsolatedBetweenDifferentAttackers() {
        Object attackerA = new Object();
        Object attackerB = new Object();

        try (var scopeA = CombatAttackContext.pushForKey(
                CombatAttackContext.AttackKind.OFFHAND_DAGGER, attackerA, null, null, true)) {
            assertNotNull(CombatAttackContext.currentForKey(attackerA));
            assertNull(CombatAttackContext.currentForKey(attackerB));

            try (var scopeB = CombatAttackContext.pushForKey(
                    CombatAttackContext.AttackKind.CLEAVE, attackerB, null, null, false)) {
                CombatAttackContext.Entry topB = CombatAttackContext.currentForKey(attackerB);
                assertNotNull(topB);
                assertEquals(CombatAttackContext.AttackKind.CLEAVE, topB.kind());
                assertNull(CombatAttackContext.currentForKey(attackerA));
            }

            CombatAttackContext.Entry restoredA = CombatAttackContext.currentForKey(attackerA);
            assertNotNull(restoredA);
            assertEquals(CombatAttackContext.AttackKind.OFFHAND_DAGGER, restoredA.kind());
            assertNull(CombatAttackContext.currentForKey(attackerB));
        }

        assertNull(CombatAttackContext.currentForKey(attackerA));
        assertNull(CombatAttackContext.currentForKey(attackerB));
        assertTrue(CombatAttackContext.isStackEmptyForTest());
    }

    @Test
    void nullAttackerAlwaysReturnsNull() {
        Object attacker = new Object();
        try (var scope = CombatAttackContext.pushForKey(
                CombatAttackContext.AttackKind.OFFHAND_DAGGER, attacker, null, null, true)) {
            assertNull(CombatAttackContext.currentFor(null));
            assertNull(CombatAttackContext.currentForKey(null));
        }
    }
}
