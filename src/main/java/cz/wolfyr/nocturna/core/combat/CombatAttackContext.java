package cz.wolfyr.nocturna.core.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Thread-local stack tracking synthetic attack origins (offhand dagger strikes and
 * secondary cleave hits) so downstream damage and effect listeners inspect the true
 * weapon stack rather than assuming {@code attacker.getMainHandItem()}.
 */
public final class CombatAttackContext {

    public enum AttackKind {
        OFFHAND_DAGGER,
        CLEAVE
    }

    public record Entry(
            AttackKind kind,
            @Nullable LivingEntity attacker,
            ItemStack weaponStack,
            boolean silverAlreadyApplied
    ) {}

    private record StackEntry(Object attackerKey, Entry entry) {}

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    private static final ThreadLocal<Deque<StackEntry>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private CombatAttackContext() {}

    public static Scope push(AttackKind kind, LivingEntity attacker, ItemStack weaponStack, boolean silverAlreadyApplied) {
        return pushForKey(kind, attacker, attacker, weaponStack, silverAlreadyApplied);
    }

    static Scope pushForKey(
            AttackKind kind,
            Object attackerKey,
            @Nullable LivingEntity attacker,
            @Nullable ItemStack weaponStack,
            boolean silverAlreadyApplied
    ) {
        Deque<StackEntry> deque = STACK.get();
        deque.push(new StackEntry(attackerKey, new Entry(kind, attacker, weaponStack, silverAlreadyApplied)));
        return () -> {
            if (!deque.isEmpty()) {
                deque.pop();
            }
            if (deque.isEmpty()) {
                STACK.remove();
            }
        };
    }

    public static @Nullable Entry currentFor(@Nullable LivingEntity attacker) {
        return currentForKey(attacker);
    }

    static @Nullable Entry currentForKey(@Nullable Object attackerKey) {
        if (attackerKey == null) {
            return null;
        }
        Deque<StackEntry> deque = STACK.get();
        StackEntry top = deque.peek();
        if (top != null && top.attackerKey() == attackerKey) {
            return top.entry();
        }
        return null;
    }

    static boolean isStackEmptyForTest() {
        return STACK.get().isEmpty();
    }
}
