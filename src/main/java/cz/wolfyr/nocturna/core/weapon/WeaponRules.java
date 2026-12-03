package cz.wolfyr.nocturna.core.weapon;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure, testable rules for weapon access, two-handed offhand penalties,
 * and special multipliers (Silver, Fist Boxer vs. undead/spirits).
 */
public final class WeaponRules {

    public static final float UNTRAINED_HUNTER_WEAPON_MULTIPLIER = 0.50F;
    public static final float TWO_HANDED_OFFHAND_MULTIPLIER = 0.75F;
    public static final float BLOCK_DAMAGE_PASS_THROUGH = 0.25F;
    public static final Identifier ARCHETYPE_HUNTER = Identifier.fromNamespaceAndPath("nocturna", "hunter");

    private WeaponRules() {}

    public static boolean isHunterTrained(@Nullable Identifier archetypeId) {
        return ARCHETYPE_HUNTER.equals(archetypeId);
    }

    /**
     * Computes the final damage multiplier for a weapon attack.
     *
     * @param requirement       weapon specification
     * @param isCreative        whether the attacker is in Creative mode
     * @param isHunter          whether the attacker has the Hunter archetype
     * @param hasOffhandItem    whether the attacker holds something in offhand
     * @param isUndeadOrSpirit  whether the target is undead or a spirit (Vex/Allay/Banshee)
     * @return combined damage multiplier
     */
    public static float calculateDamageMultiplier(
            WeaponRequirement requirement,
            boolean isCreative,
            boolean isHunter,
            boolean hasOffhandItem,
            boolean isUndeadOrSpirit
    ) {
        float multiplier = 1.0F;

        if (requirement.access() == WeaponAccess.HUNTER_EXCLUSIVE && !isCreative && !isHunter) {
            multiplier *= UNTRAINED_HUNTER_WEAPON_MULTIPLIER;
        }

        if (requirement.style() == WeaponStyle.TWO_HANDED && hasOffhandItem) {
            multiplier *= TWO_HANDED_OFFHAND_MULTIPLIER;
        }

        if (isUndeadOrSpirit && requirement.undeadMultiplier() > 1.0F) {
            multiplier *= requirement.undeadMultiplier();
        }

        return multiplier;
    }

    /**
     * Applies the weapon's damage multiplier to the current damage value (never the raw original value)
     * so prior reductions or modifiers from earlier pipeline stages are preserved.
     */
    public static float applyDamageMultiplier(float currentDamage, float multiplier) {
        if (currentDamage <= 0.0F || multiplier == 1.0F) {
            return currentDamage;
        }
        return Math.max(0.0F, currentDamage * multiplier);
    }

    /**
     * Returns true only when {@code sourcePos} is present and lies in the defender's
     * forward hemisphere (horizontal dot product &gt; 0, or 3D fallback if directly above/below).
     * Missing positions or zero-length direction vectors are treated as non-blockable.
     */
    public static boolean isFrontalAttack(
            Vec3 defenderPos,
            Vec3 defenderEyePos,
            Vec3 lookHorizontal,
            Vec3 look3D,
            @Nullable Vec3 sourcePos
    ) {
        if (sourcePos == null) {
            return false;
        }
        Vec3 toSource = sourcePos.subtract(defenderPos);
        Vec3 horizontal = new Vec3(toSource.x, 0.0D, toSource.z);
        if (horizontal.lengthSqr() >= 1.0E-6D) {
            if (lookHorizontal.lengthSqr() < 1.0E-6D) {
                return false;
            }
            return lookHorizontal.normalize().dot(horizontal.normalize()) > 0.0D;
        }
        Vec3 eyeToSource = sourcePos.subtract(defenderEyePos);
        if (eyeToSource.lengthSqr() < 1.0E-6D || look3D.lengthSqr() < 1.0E-6D) {
            return false;
        }
        return look3D.normalize().dot(eyeToSource.normalize()) > 0.0D;
    }

    public static boolean shouldShowHunterWarning(WeaponRequirement requirement, boolean isCreative, boolean isHunter) {
        return requirement.access() == WeaponAccess.HUNTER_EXCLUSIVE && !isCreative && !isHunter;
    }

    public static List<Component> buildTooltipLines(WeaponRequirement requirement) {
        List<Component> lines = new ArrayList<>();

        ChatFormatting accessColor = requirement.access() == WeaponAccess.HUNTER_EXCLUSIVE
                ? ChatFormatting.GOLD
                : ChatFormatting.GREEN;
        lines.add(Component.translatable(
                "tooltip.nocturna.weapon.category",
                Component.translatable(requirement.access().getTranslationKey()).withStyle(accessColor)
        ).withStyle(ChatFormatting.GRAY));

        ChatFormatting styleColor = switch (requirement.style()) {
            case LIGHT -> ChatFormatting.AQUA;
            case HEAVY -> ChatFormatting.YELLOW;
            case TWO_HANDED -> ChatFormatting.RED;
        };
        lines.add(Component.translatable(
                "tooltip.nocturna.weapon.style",
                Component.translatable(requirement.style().getTranslationKey()).withStyle(styleColor)
        ).withStyle(ChatFormatting.GRAY));

        if (requirement.silver()) {
            lines.add(Component.translatable("tooltip.nocturna.weapon.silver_bonus")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        if (requirement.undeadMultiplier() > 1.0F) {
            lines.add(Component.translatable("tooltip.nocturna.weapon.undead_bonus", (int) requirement.undeadMultiplier())
                    .withStyle(ChatFormatting.DARK_AQUA));
        }

        if (requirement.canBlock()) {
            lines.add(Component.translatable(
                    "tooltip.nocturna.weapon.block_quota",
                    (int) requirement.maxBlockDamage(),
                    requirement.maxBlockHits()
            ).withStyle(ChatFormatting.BLUE));
        }

        return lines;
    }

    public record BlockOutcome(
            float resultingDamage,
            float newBlockedDamage,
            int newBlockedHits,
            boolean exhausted
    ) {}

    /**
     * Evaluates a single blocked hit against the weapon's block damage and hit quotas.
     */
    public static BlockOutcome evaluateBlock(
            WeaponRequirement requirement,
            float incomingDamage,
            float currentBlockedDamage,
            int currentBlockedHits
    ) {
        if (!requirement.canBlock() || incomingDamage <= 0.0F) {
            return new BlockOutcome(incomingDamage, currentBlockedDamage, currentBlockedHits, false);
        }
        float updatedDamage = currentBlockedDamage + incomingDamage;
        int updatedHits = currentBlockedHits + 1;
        boolean exhausted = updatedHits >= requirement.maxBlockHits()
                || updatedDamage >= requirement.maxBlockDamage();
        return new BlockOutcome(incomingDamage * BLOCK_DAMAGE_PASS_THROUGH, updatedDamage, updatedHits, exhausted);
    }
}
