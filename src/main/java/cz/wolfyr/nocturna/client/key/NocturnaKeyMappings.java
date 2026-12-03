package cz.wolfyr.nocturna.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class NocturnaKeyMappings {
    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "keys"));

    public static final KeyMapping TOGGLE_FORM = new KeyMapping(
            "key.nocturna.toggle_form",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_J),
            CATEGORY
    );

    public static final KeyMapping TOGGLE_DIRE_FORM = new KeyMapping(
            "key.nocturna.toggle_dire_form",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_G),
            CATEGORY
    );

    public static final KeyMapping OPEN_SKILL_TREE = new KeyMapping(
            "key.nocturna.skill_tree",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_K),
            CATEGORY
    );

    public static final KeyMapping ACTIVATE_ABILITY = new KeyMapping(
            "key.nocturna.activate_ability",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R),
            CATEGORY
    );

    public static final KeyMapping CYCLE_ABILITY = new KeyMapping(
            "key.nocturna.cycle_ability",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_V),
            CATEGORY
    );

    public static final KeyMapping OPEN_APPEARANCE_EDITOR = new KeyMapping(
            "key.nocturna.appearance_editor",
            KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN,
            CATEGORY
    );

    private NocturnaKeyMappings() {}
}
