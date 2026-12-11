package cz.wolfyr.nocturna.core.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Direct Curios API implementation.
 * Only ever class-loaded when {@link CuriosCompat#isLoaded()} returns {@code true}.
 */
final class CuriosCompatImpl {

    private CuriosCompatImpl() {
    }

    static Optional<ItemStack> findEquippedItem(LivingEntity entity, Predicate<ItemStack> predicate) {
        return CuriosApi.getCuriosInventory(entity)
                .flatMap(handler -> handler.findFirstCurio(predicate))
                .map(SlotResult::stack);
    }

    static List<ItemStack> findAllEquippedItems(LivingEntity entity, Predicate<ItemStack> predicate) {
        return CuriosApi.getCuriosInventory(entity)
                .map(handler -> handler.findCurios(predicate).stream()
                        .map(SlotResult::stack)
                        .toList())
                .orElse(List.of());
    }
}
