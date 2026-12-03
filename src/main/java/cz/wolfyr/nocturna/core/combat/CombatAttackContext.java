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
            LivingEntity attacker,
            ItemStack weaponStack,
            boolean silverAlreadyApplied
    ) {}

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    private static final ThreadLocal<Deque<Entry>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private CombatAttackContext() {}

    public static Scope push(AttackKind kind, LivingEntity attacker, ItemStack weaponStack, boolean silverAlreadyApplied) {
        Deque<Entry> deque = STACK.get();
        deque.push(new Entry(kind, attacker, weaponStack, silverAlreadyApplied));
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
        if (attacker == null) {
            return null;
        }
        Deque<Entry> deque = STACK.get();
        Entry top = deque.peek();
        if (top != null && top.attacker() == attacker) {
            return top;
        }
        return null;
    }
}
