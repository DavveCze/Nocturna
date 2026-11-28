package cz.wolfyr.nocturna.core.skill;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Objects;

public record AbilityDefinition(
        Identifier id,
        AbilityBranch branch,
        AbilityType type,
        int cost,
        List<Identifier> parents,
        int column,
        int row
) {
    public AbilityDefinition {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(branch, "branch cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        parents = List.copyOf(parents);
    }

    public String getNameKey() {
        return "skill." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public String getDescriptionKey() {
        return "skill." + id.getNamespace() + "." + id.getPath().replace('/', '.') + ".desc";
    }

    public Component getName() {
        return Component.translatable(getNameKey());
    }

    public Component getDescription() {
        return Component.translatable(getDescriptionKey());
    }
}
