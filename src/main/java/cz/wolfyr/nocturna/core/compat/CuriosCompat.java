package cz.wolfyr.nocturna.core.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Safe soft-dependency facade for Curios API.
 * All direct Curios API imports are isolated in {@link CuriosCompatImpl} so that
 * Nocturna loads and runs cleanly when Curios is not installed.
 */
public final class CuriosCompat {

    private static final String CURIOS_MOD_ID = "curios";

    private CuriosCompat() {
    }

    /**
     * Returns {@code true} if the Curios mod is loaded in the current environment.
     */
    public static boolean isLoaded() {
        ModList modList = ModList.get();
        return modList != null && modList.isLoaded(CURIOS_MOD_ID);
    }

    /**
     * Finds the first equipped Curio item on {@code entity} matching {@code predicate}.
     * Returns {@link Optional#empty()} if Curios is not loaded or no matching item is equipped.
     */
    public static Optional<ItemStack> findEquippedItem(LivingEntity entity, Predicate<ItemStack> predicate) {
        if (!isLoaded() || entity == null || predicate == null) {
            return Optional.empty();
        }
        return CuriosCompatImpl.findEquippedItem(entity, predicate);
    }

    /**
     * Finds all equipped Curio items on {@code entity} matching {@code predicate}.
     * Returns an empty list if Curios is not loaded or no matching items are equipped.
     */
    public static List<ItemStack> findAllEquippedItems(LivingEntity entity, Predicate<ItemStack> predicate) {
        if (!isLoaded() || entity == null || predicate == null) {
            return List.of();
        }
        return CuriosCompatImpl.findAllEquippedItems(entity, predicate);
    }

    /**
     * Returns {@code true} if {@code entity} has at least one instance of {@code item} equipped in a Curios slot.
     */
    public static boolean hasEquippedItem(LivingEntity entity, Item item) {
        if (!isLoaded() || entity == null || item == null) {
            return false;
        }
        return findEquippedItem(entity, stack -> !stack.isEmpty() && stack.is(item)).isPresent();
    }
}
