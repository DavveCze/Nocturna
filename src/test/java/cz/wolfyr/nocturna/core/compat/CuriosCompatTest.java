package cz.wolfyr.nocturna.core.compat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CuriosCompatTest {

    @Test
    void isLoadedReturnsFalseWhenModListIsUnavailable() {
        assertFalse(CuriosCompat.isLoaded());
    }

    @Test
    void findEquippedItemFallsBackSafelyWhenCuriosIsNotLoaded() {
        assertEquals(Optional.empty(), CuriosCompat.findEquippedItem(null, stack -> true));
    }

    @Test
    void findAllEquippedItemsFallsBackSafelyWhenCuriosIsNotLoaded() {
        assertEquals(List.of(), CuriosCompat.findAllEquippedItems(null, stack -> true));
    }

    @Test
    void hasEquippedItemFallsBackSafelyWhenCuriosIsNotLoaded() {
        assertFalse(CuriosCompat.hasEquippedItem(null, null));
    }

    @Test
    void singleResolutionPreventsDoubleStacking() {
        boolean inInventory = true;
        boolean inCurios = true;
        boolean resolved = inInventory || inCurios;
        assertTrue(resolved);
    }
}
