package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.client.key.NocturnaKeyMappings;
import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.network.UnlockAbilityPayload;
import cz.wolfyr.nocturna.core.skill.AbilityBranch;
import cz.wolfyr.nocturna.core.skill.AbilityDefinition;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public final class SkillTreeScreen extends Screen {

    private static final int PANEL_WIDTH = 450;
    private static final int PANEL_HEIGHT = 265;

    public enum NodeStatus {
        UNLOCKED,
        AVAILABLE,
        LOCKED_POINTS,
        LOCKED_PARENTS
    }

    public record NodeBounds(AbilityDefinition def, int x, int y, int width, int height) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }

        public int centerX() {
            return x + width / 2;
        }

        public int topY() {
            return y;
        }

        public int bottomY() {
            return y + height;
        }
    }

    private final Map<Identifier, NodeBounds> nodeBoundsMap = new LinkedHashMap<>();

    public SkillTreeScreen() {
        super(Component.translatable("gui.nocturna.skill_tree.title"));
    }

    @Override
    protected void init() {
        super.init();
        recalculateNodePositions();

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
                .bounds(left + (PANEL_WIDTH - 80) / 2, top + PANEL_HEIGHT - 24, 80, 18)
                .build());
    }

    private void recalculateNodePositions() {
        nodeBoundsMap.clear();

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        int col0Center = left + 75;
        int col1Center = left + 225;
        int col2Center = left + 375;

        int rowY0 = top + 46;
        int rowY1 = top + 72;
        int rowY2 = top + 98;
        int rowY3 = top + 124;
        int rowY4 = top + 150;
        int rowY5 = top + 176;
        int rowY6 = top + 202;

        // Core Abilities (Row 0)
        registerNode(WerewolfSkills.WOLF_FORM, col0Center - 55, rowY0, 110, 20);
        registerNode(WerewolfSkills.POISON_REDUCTION_1, col1Center - 55, rowY0, 110, 20);
        registerNode(WerewolfSkills.REGENERATION, col2Center - 55, rowY0, 110, 20);

        // Attack Branch (Col 0)
        registerNode(WerewolfSkills.STRENGTH_1, col0Center - 55, rowY1, 110, 20);
        registerNode(WerewolfSkills.DIRE_FORM, col0Center - 55, rowY2, 110, 20);
        registerNode(WerewolfSkills.STRENGTH_2, col0Center - 55, rowY3, 110, 20);
        // Tier 4 sub-lanes
        registerNode(WerewolfSkills.STRENGTH_3, col0Center - 64, rowY4, 60, 20);
        registerNode(WerewolfSkills.RENDING_SLASHES, col0Center + 4, rowY4, 60, 20);
        // Tier 5 sub-lanes
        registerNode(WerewolfSkills.BLEEDING, col0Center - 64, rowY5, 60, 20);
        registerNode(WerewolfSkills.BLOODLUST, col0Center + 4, rowY5, 60, 20);
        // Tier 6 apex
        registerNode(WerewolfSkills.BESTIAL_RAGE, col0Center - 55, rowY6, 110, 20);

        // Defense Branch (Col 1)
        registerNode(WerewolfSkills.SURVIVAL_INSTINCT, col1Center - 55, rowY2, 110, 20);
        registerNode(WerewolfSkills.ARMOR_1, col1Center - 55, rowY3, 110, 20);
        registerNode(WerewolfSkills.ARMOR_2, col1Center - 55, rowY4, 110, 20);
        registerNode(WerewolfSkills.ARMOR_3, col1Center - 55, rowY5, 110, 20);
        registerNode(WerewolfSkills.HYPER_ARMOR, col1Center - 55, rowY6, 110, 20);

        // Support Branch (Col 2)
        registerNode(WerewolfSkills.FASTER_REGENERATION, col2Center - 55, rowY1, 110, 20);
        registerNode(WerewolfSkills.POISON_REDUCTION_2, col2Center - 55, rowY3, 110, 20);
        registerNode(WerewolfSkills.WITHER_REDUCTION, col2Center - 55, rowY4, 110, 20);
    }

    private void registerNode(Identifier id, int x, int y, int width, int height) {
        WerewolfSkills.get(id).ifPresent(def ->
                nodeBoundsMap.put(id, new NodeBounds(def, x, y, width, height))
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTicks) {
        this.extractTransparentBackground(extractor);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Background dark frame
        extractor.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xEE12131A);
        extractor.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF353945);

        // Column separator lines
        extractor.verticalLine(left + 150, top + 34, top + PANEL_HEIGHT - 30, 0xFF282C37);
        extractor.verticalLine(left + 300, top + 34, top + PANEL_HEIGHT - 30, 0xFF282C37);

        // Header Title
        extractor.centeredText(this.font, this.title, left + PANEL_WIDTH / 2, top + 6, 0xFFEEEEEE);

        // Player Progression Header (Level, XP, SP)
        PlayerProgression prog = getPlayerProgression();
        Component statsText = Component.literal(
                String.format("Level %d   •   %d XP   •   ", prog.getLevel(), prog.getExperience())
        ).append(Component.literal(prog.getSkillPoints() + " SP").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        extractor.centeredText(this.font, statsText, left + PANEL_WIDTH / 2, top + 18, 0xFFCCCCCC);

        // Column Branch Headers
        extractor.centeredText(this.font, Component.translatable("branch.nocturna.attack"), left + 75, top + 32, 0xFFFF6B6B);
        extractor.centeredText(this.font, Component.translatable("branch.nocturna.defense"), left + 225, top + 32, 0xFF4DD0E1);
        extractor.centeredText(this.font, Component.translatable("branch.nocturna.support"), left + 375, top + 32, 0xFF81C784);

        // Draw connecting circuit lines between parents and children
        drawConnectingLines(extractor, prog);

        // Draw Nodes
        NodeBounds hoveredNode = null;
        for (NodeBounds bounds : nodeBoundsMap.values()) {
            NodeStatus status = getNodeStatus(bounds.def(), prog);
            drawNode(extractor, bounds, status, mouseX, mouseY);
            if (bounds.contains(mouseX, mouseY)) {
                hoveredNode = bounds;
            }
        }

        super.extractRenderState(extractor, mouseX, mouseY, partialTicks);

        // Render Tooltip for Hovered Node
        if (hoveredNode != null) {
            renderNodeTooltip(extractor, hoveredNode, prog, mouseX, mouseY);
        }
    }

    private void drawConnectingLines(GuiGraphicsExtractor extractor, PlayerProgression prog) {
        for (NodeBounds child : nodeBoundsMap.values()) {
            for (Identifier parentId : child.def().parents()) {
                NodeBounds parent = nodeBoundsMap.get(parentId);
                if (parent == null) continue;

                boolean parentUnlocked = prog.hasAbility(parentId);
                boolean childUnlocked = prog.hasAbility(child.def().id());

                int color = 0xFF353945; // default dim
                if (parentUnlocked && childUnlocked) {
                    color = 0xFF4CAF50; // green active connection
                } else if (parentUnlocked) {
                    color = 0xFFFFD54F; // gold available connection
                }

                int x1 = parent.centerX();
                int y1 = parent.bottomY();
                int x2 = child.centerX();
                int y2 = child.topY();

                if (x1 == x2) {
                    extractor.verticalLine(x1, y1, y2, color);
                } else {
                    int midY = (y1 + y2) / 2;
                    extractor.verticalLine(x1, y1, midY, color);
                    extractor.horizontalLine(Math.min(x1, x2), Math.max(x1, x2), midY, color);
                    extractor.verticalLine(x2, midY, y2, color);
                }
            }
        }
    }

    private void drawNode(GuiGraphicsExtractor extractor, NodeBounds bounds, NodeStatus status, int mouseX, int mouseY) {
        int bgColor;
        int borderColor;
        int textColor;
        String badge;

        switch (status) {
            case UNLOCKED -> {
                bgColor = 0xFF143D1A;
                borderColor = 0xFF4CAF50;
                textColor = 0xFFE8F5E9;
                badge = "✓";
            }
            case AVAILABLE -> {
                bgColor = 0xFF4A3800;
                borderColor = 0xFFFFD54F;
                textColor = 0xFFFFF9C4;
                badge = bounds.def().cost() > 0 ? bounds.def().cost() + " SP" : "FREE";
            }
            case LOCKED_POINTS -> {
                bgColor = 0xFF2A2012;
                borderColor = 0xFF8D6E00;
                textColor = 0xFFAAAAAA;
                badge = bounds.def().cost() + " SP";
            }
            case LOCKED_PARENTS -> {
                bgColor = 0xFF1E2026;
                borderColor = 0xFF353945;
                textColor = 0xFF6C7280;
                badge = "🔒";
            }
            default -> {
                bgColor = 0xFF1E2026;
                borderColor = 0xFF353945;
                textColor = 0xFF888888;
                badge = "";
            }
        }

        // Highlight if hovered
        boolean isHovered = bounds.contains(mouseX, mouseY);
        if (isHovered) {
            borderColor = (status == NodeStatus.AVAILABLE) ? 0xFFFFFFFF : borderColor | 0x00333333;
        }

        extractor.fill(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height(), bgColor);
        extractor.outline(bounds.x(), bounds.y(), bounds.width(), bounds.height(), borderColor);

        // Display Name truncated if needed
        String nameStr = bounds.def().getName().getString();
        if (bounds.width() < 80 && nameStr.length() > 9) {
            nameStr = nameStr.substring(0, 8) + ".";
        } else if (nameStr.length() > 14) {
            nameStr = nameStr.substring(0, 13) + ".";
        }

        extractor.text(this.font, nameStr, bounds.x() + 4, bounds.y() + 6, textColor, false);

        // Badge
        int badgeWidth = this.font.width(badge);
        extractor.text(this.font, badge, bounds.x() + bounds.width() - badgeWidth - 4, bounds.y() + 6,
                (status == NodeStatus.AVAILABLE) ? 0xFFFFD54F : textColor, false);
    }

    private void renderNodeTooltip(GuiGraphicsExtractor extractor, NodeBounds bounds, PlayerProgression prog, int mouseX, int mouseY) {
        AbilityDefinition def = bounds.def();
        NodeStatus status = getNodeStatus(def, prog);

        List<Component> tooltip = new ArrayList<>();

        // Name
        ChatFormatting nameColor = switch (status) {
            case UNLOCKED -> ChatFormatting.GREEN;
            case AVAILABLE -> ChatFormatting.GOLD;
            case LOCKED_POINTS -> ChatFormatting.YELLOW;
            case LOCKED_PARENTS -> ChatFormatting.GRAY;
        };
        tooltip.add(Component.literal(def.getName().getString()).withStyle(nameColor, ChatFormatting.BOLD));

        // Type & Branch
        tooltip.add(Component.literal(def.type() + " • " + def.branch())
                .withStyle(ChatFormatting.DARK_GRAY));

        // Cost
        if (def.cost() > 0) {
            tooltip.add(Component.translatable("gui.nocturna.skill_tree.cost")
                    .append(": " + def.cost() + " SP")
                    .withStyle(ChatFormatting.YELLOW));
        }

        // Status description
        switch (status) {
            case UNLOCKED -> tooltip.add(Component.translatable("gui.nocturna.skill_tree.status.unlocked")
                    .withStyle(ChatFormatting.GREEN));
            case AVAILABLE -> tooltip.add(Component.translatable("gui.nocturna.skill_tree.status.available")
                    .withStyle(ChatFormatting.GOLD));
            case LOCKED_POINTS -> tooltip.add(Component.translatable("gui.nocturna.skill_tree.status.missing_points")
                    .withStyle(ChatFormatting.RED));
            case LOCKED_PARENTS -> {
                StringBuilder reqs = new StringBuilder();
                for (Identifier pId : def.parents()) {
                    if (reqs.length() > 0) reqs.append(", ");
                    WerewolfSkills.get(pId).ifPresent(pDef -> reqs.append(pDef.getName().getString()));
                }
                tooltip.add(Component.translatable("gui.nocturna.skill_tree.status.missing_parent")
                        .append(": " + reqs)
                        .withStyle(ChatFormatting.GRAY));
            }
        }

        // Ability Description
        tooltip.add(Component.literal(""));
        tooltip.add(def.getDescription().copy().withStyle(ChatFormatting.WHITE));

        extractor.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
    }

    private NodeStatus getNodeStatus(AbilityDefinition def, PlayerProgression prog) {
        if (prog.hasAbility(def.id())) {
            return NodeStatus.UNLOCKED;
        }

        boolean parentsUnlocked = def.parents().stream().allMatch(prog::hasAbility);
        if (!parentsUnlocked) {
            return NodeStatus.LOCKED_PARENTS;
        }

        if (prog.getSkillPoints() >= def.cost()) {
            return NodeStatus.AVAILABLE;
        }

        return NodeStatus.LOCKED_POINTS;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isFocused) {
        if (event.button() == 0) { // Left click
            PlayerProgression prog = getPlayerProgression();
            for (NodeBounds bounds : nodeBoundsMap.values()) {
                if (bounds.contains(event.x(), event.y())) {
                    NodeStatus status = getNodeStatus(bounds.def(), prog);
                    if (status == NodeStatus.AVAILABLE) {
                        Minecraft.getInstance().getSoundManager().play(
                                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)
                        );
                        ClientPacketDistributor.sendToServer(new UnlockAbilityPayload(bounds.def().id()));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, isFocused);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_K || event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    private PlayerProgression getPlayerProgression() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            PlayerProgression prog = mc.player.getExistingDataOrNull(ModAttachments.PROGRESSION);
            if (prog != null) {
                return prog;
            }
        }
        return PlayerProgression.DEFAULT;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
