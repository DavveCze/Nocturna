package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.network.UnlockAbilityPayload;
import cz.wolfyr.nocturna.core.skill.AbilityBranch;
import cz.wolfyr.nocturna.core.skill.AbilityDefinition;
import cz.wolfyr.nocturna.core.skill.ArchetypeSkillTree;
import cz.wolfyr.nocturna.core.skill.ParentRequirement;
import cz.wolfyr.nocturna.core.skill.SkillRegistry;
import cz.wolfyr.nocturna.core.skill.SkillService;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public final class SkillTreeScreen extends Screen {

    private static final int PANEL_WIDTH = 460;
    private static final int PANEL_HEIGHT = 270;

    public enum Tab {
        ALL("gui.nocturna.skill_tree.tab.all"),
        ATTACK("gui.nocturna.skill_tree.tab.attack"),
        DEFENSE("gui.nocturna.skill_tree.tab.defense"),
        SUPPORT("gui.nocturna.skill_tree.tab.support");

        private final String key;

        Tab(String key) {
            this.key = key;
        }

        public Component getTitle() {
            return Component.translatable(key);
        }
    }

    public enum NodeStatus {
        UNLOCKED,
        AVAILABLE,
        LOCKED_POINTS,
        LOCKED_PARENTS,
        EXCLUDED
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

    private final Identifier archetypeId;
    private Tab currentTab = Tab.ALL;
    private final Map<Identifier, NodeBounds> nodeBoundsMap = new LinkedHashMap<>();

    public SkillTreeScreen() {
        this(resolveCurrentArchetypeId());
    }

    public SkillTreeScreen(Identifier archetypeId) {
        super(resolveTitle(archetypeId));
        this.archetypeId = archetypeId;
    }

    private static Identifier resolveCurrentArchetypeId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            PlayerTransformation trans = mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            if (trans != null && trans.getArchetypeId().isPresent()) {
                return trans.getArchetypeId().get();
            }
        }
        return NocturnaConstants.ARCHETYPE_WEREWOLF;
    }

    private static Component resolveTitle(Identifier archetypeId) {
        if (NocturnaConstants.ARCHETYPE_WEREWOLF.equals(archetypeId)) {
            return Component.translatable("gui.nocturna.skill_tree.title");
        }
        return Component.translatable("gui." + archetypeId.getNamespace() + ".skill_tree." + archetypeId.getPath().replace('/', '.') + ".title");
    }

    @Override
    protected void init() {
        super.init();
        recalculateNodePositions();

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Bottom Done Button
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
                .bounds(left + (PANEL_WIDTH - 80) / 2, top + PANEL_HEIGHT - 23, 80, 18)
                .build());

        // Branch Tabs
        int tabWidth = 68;
        int tabHeight = 16;
        int startX = left + 14;
        int tabY = top + 26;

        for (Tab tab : Tab.values()) {
            this.addRenderableWidget(Button.builder(tab.getTitle(), btn -> {
                this.currentTab = tab;
                recalculateNodePositions();
            }).bounds(startX, tabY, tabWidth, tabHeight).build());
            startX += tabWidth + 4;
        }
    }

    private void recalculateNodePositions() {
        nodeBoundsMap.clear();

        if (!NocturnaConstants.ARCHETYPE_WEREWOLF.equals(archetypeId)) {
            recalculateGenericLayout();
            return;
        }

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        int rowY0 = top + 52;
        int rowY1 = top + 80;
        int rowY2 = top + 108;
        int rowY3 = top + 136;
        int rowY4 = top + 164;
        int rowY5 = top + 192;
        int rowY6 = top + 220;

        if (currentTab == Tab.ALL) {
            int col0Center = left + 76;
            int col1Center = left + 228;
            int col2Center = left + 380;

            // Core Row
            registerNode(WerewolfSkills.WOLF_FORM, col0Center - 54, rowY0, 108, 18);
            registerNode(WerewolfSkills.REGENERATION, col1Center - 54, rowY0, 108, 18);
            registerNode(WerewolfSkills.POISON_REDUCTION_1, col2Center - 54, rowY0, 108, 18);

            // Attack Branch (Col 0)
            registerNode(WerewolfSkills.STRENGTH_1, col0Center - 54, rowY1, 108, 18);
            registerNode(WerewolfSkills.DIRE_FORM, col0Center - 54, rowY2, 108, 18);
            registerNode(WerewolfSkills.STRENGTH_2, col0Center - 54, rowY3, 108, 18);
            // Split A/B
            registerNode(WerewolfSkills.STRENGTH_3, col0Center - 58, rowY4, 56, 18);
            registerNode(WerewolfSkills.RENDING_SLASHES, col0Center + 2, rowY4, 56, 18);
            registerNode(WerewolfSkills.BLEEDING, col0Center - 58, rowY5, 56, 18);
            registerNode(WerewolfSkills.BLOODLUST, col0Center + 2, rowY5, 56, 18);
            registerNode(WerewolfSkills.BESTIAL_RAGE, col0Center - 54, rowY6, 108, 18);

            // Defense Branch (Col 1)
            registerNode(WerewolfSkills.FASTER_REGENERATION, col1Center - 54, rowY1, 108, 18);
            registerNode(WerewolfSkills.SURVIVAL_INSTINCT, col1Center - 54, rowY2, 108, 18);
            registerNode(WerewolfSkills.ARMOR_1, col1Center - 54, rowY3, 108, 18);
            // Split A/B
            registerNode(WerewolfSkills.ARMOR_2, col1Center - 58, rowY4, 56, 18);
            registerNode(WerewolfSkills.POISON_REDUCTION_2, col1Center + 2, rowY4, 56, 18);
            registerNode(WerewolfSkills.ARMOR_3, col1Center - 58, rowY5, 56, 18);
            registerNode(WerewolfSkills.WITHER_REDUCTION, col1Center + 2, rowY5, 56, 18);
            registerNode(WerewolfSkills.HYPER_ARMOR, col1Center - 54, rowY6, 108, 18);

            // Support Branch (Col 2 - Compact 3-way split)
            registerNode(WerewolfSkills.NIGHT_PROWLER, col2Center - 54, rowY1, 108, 18);
            registerNode(WerewolfSkills.PACK_SPIRIT, col2Center - 54, rowY2, 108, 18);
            registerNode(WerewolfSkills.UNPLEASANT_PRESENCE, col2Center - 54, rowY3, 108, 18);
            // Triple Split (3 sub-columns of width 36px)
            registerNode(WerewolfSkills.BORN_LEADER, col2Center - 58, rowY4, 36, 18);
            registerNode(WerewolfSkills.BESTIAL_INSTINCTS, col2Center - 18, rowY4, 36, 18);
            registerNode(WerewolfSkills.HUMAN_METABOLISM, col2Center + 22, rowY4, 36, 18);

            registerNode(WerewolfSkills.WOLF_MASTER, col2Center - 58, rowY5, 36, 18);
            registerNode(WerewolfSkills.BURY, col2Center - 18, rowY5, 36, 18);
            registerNode(WerewolfSkills.MOON_SERVANT, col2Center + 22, rowY5, 36, 18);

            registerNode(WerewolfSkills.ALPHA_STRIKE, col2Center - 58, rowY6, 36, 18);
            registerNode(WerewolfSkills.TRACKING, col2Center - 18, rowY6, 36, 18);
            registerNode(WerewolfSkills.VOLUNTARY_SHAPESHIFTER, col2Center + 22, rowY6, 36, 18);

        } else if (currentTab == Tab.ATTACK) {
            int center = left + PANEL_WIDTH / 2;
            registerNode(WerewolfSkills.WOLF_FORM, center - 60, rowY0, 120, 20);
            registerNode(WerewolfSkills.STRENGTH_1, center - 60, rowY1, 120, 20);
            registerNode(WerewolfSkills.DIRE_FORM, center - 60, rowY2, 120, 20);
            registerNode(WerewolfSkills.STRENGTH_2, center - 60, rowY3, 120, 20);

            // Split lanes
            registerNode(WerewolfSkills.STRENGTH_3, center - 110, rowY4, 100, 20);
            registerNode(WerewolfSkills.RENDING_SLASHES, center + 10, rowY4, 100, 20);

            registerNode(WerewolfSkills.BLEEDING, center - 110, rowY5, 100, 20);
            registerNode(WerewolfSkills.BLOODLUST, center + 10, rowY5, 100, 20);

            registerNode(WerewolfSkills.BESTIAL_RAGE, center - 70, rowY6, 140, 20);

        } else if (currentTab == Tab.DEFENSE) {
            int center = left + PANEL_WIDTH / 2;
            registerNode(WerewolfSkills.REGENERATION, center - 60, rowY0, 120, 20);
            registerNode(WerewolfSkills.FASTER_REGENERATION, center - 60, rowY1, 120, 20);
            registerNode(WerewolfSkills.SURVIVAL_INSTINCT, center - 60, rowY2, 120, 20);
            registerNode(WerewolfSkills.ARMOR_1, center - 60, rowY3, 120, 20);

            // Split lanes
            registerNode(WerewolfSkills.ARMOR_2, center - 110, rowY4, 100, 20);
            registerNode(WerewolfSkills.POISON_REDUCTION_2, center + 10, rowY4, 100, 20);

            registerNode(WerewolfSkills.ARMOR_3, center - 110, rowY5, 100, 20);
            registerNode(WerewolfSkills.WITHER_REDUCTION, center + 10, rowY5, 100, 20);

            registerNode(WerewolfSkills.HYPER_ARMOR, center - 70, rowY6, 140, 20);

        } else if (currentTab == Tab.SUPPORT) {
            int center = left + PANEL_WIDTH / 2;
            registerNode(WerewolfSkills.POISON_REDUCTION_1, center - 60, rowY0, 120, 20);
            registerNode(WerewolfSkills.NIGHT_PROWLER, center - 60, rowY1, 120, 20);
            registerNode(WerewolfSkills.PACK_SPIRIT, center - 60, rowY2, 120, 20);
            registerNode(WerewolfSkills.UNPLEASANT_PRESENCE, center - 60, rowY3, 120, 20);

            // 3 wide lanes
            int laneA = center - 160;
            int laneB = center - 45;
            int laneC = center + 70;
            int laneWidth = 90;

            registerNode(WerewolfSkills.BORN_LEADER, laneA, rowY4, laneWidth, 20);
            registerNode(WerewolfSkills.BESTIAL_INSTINCTS, laneB, rowY4, laneWidth, 20);
            registerNode(WerewolfSkills.HUMAN_METABOLISM, laneC, rowY4, laneWidth, 20);

            registerNode(WerewolfSkills.WOLF_MASTER, laneA, rowY5, laneWidth, 20);
            registerNode(WerewolfSkills.BURY, laneB, rowY5, laneWidth, 20);
            registerNode(WerewolfSkills.MOON_SERVANT, laneC, rowY5, laneWidth, 20);

            registerNode(WerewolfSkills.ALPHA_STRIKE, laneA, rowY6, laneWidth, 20);
            registerNode(WerewolfSkills.TRACKING, laneB, rowY6, laneWidth, 20);
            registerNode(WerewolfSkills.VOLUNTARY_SHAPESHIFTER, laneC, rowY6, laneWidth, 20);
        }
    }

    private void recalculateGenericLayout() {
        Optional<ArchetypeSkillTree> treeOpt = SkillRegistry.getTree(archetypeId);
        if (treeOpt.isEmpty()) {
            return;
        }

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int rowStartY = top + 52;
        int rowStepY = 28;

        for (AbilityDefinition def : treeOpt.get().getAllSkills()) {
            if (!matchesCurrentTab(def.branch())) {
                continue;
            }
            int y = rowStartY + def.row() * rowStepY;
            if (currentTab == Tab.ALL) {
                int branchCenter = switch (def.branch()) {
                    case CORE -> left + 76 + def.column() * 152;
                    case ATTACK -> left + 76;
                    case DEFENSE -> left + 228;
                    case SUPPORT -> left + 380;
                };
                int xOffset = def.branch() == AbilityBranch.CORE ? 0 : def.column() * 48;
                int width = def.branch() == AbilityBranch.CORE || def.column() == 0 ? 108 : 56;
                nodeBoundsMap.put(def.id(), new NodeBounds(def, branchCenter - width / 2 + xOffset, y, width, 18));
            } else {
                int center = left + PANEL_WIDTH / 2;
                int width = def.column() == 0 ? 120 : 100;
                int x = center - width / 2 + def.column() * 110;
                nodeBoundsMap.put(def.id(), new NodeBounds(def, x, y, width, 20));
            }
        }
    }

    private boolean matchesCurrentTab(AbilityBranch branch) {
        return switch (currentTab) {
            case ALL -> true;
            case ATTACK -> branch == AbilityBranch.ATTACK || branch == AbilityBranch.CORE;
            case DEFENSE -> branch == AbilityBranch.DEFENSE || branch == AbilityBranch.CORE;
            case SUPPORT -> branch == AbilityBranch.SUPPORT || branch == AbilityBranch.CORE;
        };
    }

    private void registerNode(Identifier id, int x, int y, int width, int height) {
        SkillRegistry.getSkill(archetypeId, id).ifPresent(def ->
                nodeBoundsMap.put(id, new NodeBounds(def, x, y, width, height))
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTicks) {
        this.extractTransparentBackground(extractor);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Advancements-style outer frame
        extractor.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF2B2B2B);
        extractor.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF000000);
        extractor.outline(left + 1, top + 1, PANEL_WIDTH - 2, PANEL_HEIGHT - 2, 0xFF555555);

        // Tiled Vanilla block texture inside tree viewport
        int treeLeft = left + 8;
        int treeTop = top + 45;
        int treeRight = left + PANEL_WIDTH - 8;
        int treeBottom = top + PANEL_HEIGHT - 28;
        Identifier bgTex = NocturnaConstants.ARCHETYPE_HUNTER.equals(archetypeId)
                ? Identifier.withDefaultNamespace("textures/block/dark_oak_planks.png")
                : Identifier.withDefaultNamespace("textures/block/polished_blackstone_bricks.png");
        for (int tx = treeLeft; tx < treeRight; tx += 16) {
            int w = Math.min(16, treeRight - tx);
            for (int ty = treeTop; ty < treeBottom; ty += 16) {
                int h = Math.min(16, treeBottom - ty);
                extractor.blit(RenderPipelines.GUI_TEXTURED, bgTex, tx, ty, 0.0F, 0.0F, w, h, 16, 16);
            }
        }
        extractor.fill(treeLeft, treeTop, treeRight, treeBottom, 0x88000000);
        extractor.outline(treeLeft, treeTop, treeRight - treeLeft, treeBottom - treeTop, 0xFF141414);

        // Header Title
        extractor.centeredText(this.font, this.title, left + PANEL_WIDTH / 2, top + 5, 0xFFEEEEEE);

        // Player Progression Header (Level, XP, SP)
        PlayerProgression prog = getPlayerProgression();
        Component statsText = Component.literal(
                String.format("Level %d   •   %d XP   •   ", prog.getLevel(), prog.getExperience())
        ).append(Component.literal(prog.getSkillPoints() + " SP").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        extractor.centeredText(this.font, statsText, left + PANEL_WIDTH / 2, top + 15, 0xFFCCCCCC);

        if (currentTab == Tab.ALL) {
            // Column separator lines
            extractor.verticalLine(left + 152, top + 46, top + PANEL_HEIGHT - 28, 0xFF282C37);
            extractor.verticalLine(left + 304, top + 46, top + PANEL_HEIGHT - 28, 0xFF282C37);

            // Column Branch Headers
            extractor.centeredText(this.font, Component.translatable("branch.nocturna.attack"), left + 76, top + 43, 0xFFFF6B6B);
            extractor.centeredText(this.font, Component.translatable("branch.nocturna.defense"), left + 228, top + 43, 0xFF4DD0E1);
            extractor.centeredText(this.font, Component.translatable("branch.nocturna.support"), left + 380, top + 43, 0xFF81C784);
        }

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
                boolean childExcluded = SkillService.isAbilityExcluded(archetypeId, prog, child.def().id());

                int color = 0xFF353945; // default dim
                if (childExcluded) {
                    color = 0xFF26262B; // excluded path
                } else if (parentUnlocked && childUnlocked) {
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
        boolean obtained = status == NodeStatus.UNLOCKED;
        int cost = bounds.def().cost();
        String frameType = cost >= 3 ? "challenge" : (cost == 2 ? "goal" : "task");
        Identifier frameSprite = Identifier.withDefaultNamespace(
                "advancements/" + frameType + "_frame_" + (obtained ? "obtained" : "unobtained")
        );

        int centerX = bounds.centerX();
        int centerY = bounds.y() + bounds.height() / 2;
        int frameX = centerX - 13;
        int frameY = centerY - 13;

        if (status == NodeStatus.AVAILABLE) {
            extractor.fill(frameX - 1, frameY - 1, frameX + 27, frameY + 27, 0x55FFD54F);
        } else if (status == NodeStatus.EXCLUDED) {
            extractor.fill(frameX - 1, frameY - 1, frameX + 27, frameY + 27, 0x44AA2222);
        }

        extractor.blitSprite(RenderPipelines.GUI_TEXTURED, frameSprite, frameX, frameY, 26, 26);

        ItemStack icon = resolveNodeIcon(bounds.def());
        extractor.item(icon, centerX - 8, centerY - 8);

        if (bounds.contains(mouseX, mouseY) && status != NodeStatus.EXCLUDED) {
            extractor.outline(frameX - 1, frameY - 1, 28, 28, 0xFFFFFFFF);
        }

        if (status == NodeStatus.AVAILABLE) {
            String costLabel = bounds.def().cost() > 0 ? bounds.def().cost() + " SP" : "FREE";
            extractor.centeredText(this.font, costLabel, centerX, frameY + 27, 0xFFFFD54F);
        }
    }

    private ItemStack resolveNodeIcon(AbilityDefinition def) {
        if (NocturnaConstants.ARCHETYPE_HUNTER.equals(archetypeId)) {
            return switch (def.branch()) {
                case ATTACK -> def.cost() >= 2 ? new ItemStack(ModItems.SILVER_SWORD.get()) : new ItemStack(ModItems.SILVER_DAGGER.get());
                case DEFENSE -> new ItemStack(Items.SHIELD);
                case SUPPORT -> new ItemStack(ModItems.BANDAGE.get());
                default -> new ItemStack(ModItems.SILVER_DAGGER.get());
            };
        }
        return switch (def.branch()) {
            case ATTACK -> new ItemStack(Items.IRON_SWORD);
            case DEFENSE -> new ItemStack(Items.IRON_CHESTPLATE);
            case SUPPORT -> new ItemStack(Items.BONE);
            default -> new ItemStack(Items.BONE);
        };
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
            case EXCLUDED -> ChatFormatting.DARK_RED;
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
                    if (reqs.length() > 0) reqs.append(def.parentRequirement() == ParentRequirement.ANY ? " OR " : ", ");
                    SkillRegistry.getSkill(archetypeId, pId).ifPresent(pDef -> reqs.append(pDef.getName().getString()));
                }
                tooltip.add(Component.translatable("gui.nocturna.skill_tree.status.missing_parent")
                        .append(": " + reqs)
                        .withStyle(ChatFormatting.GRAY));
            }
            case EXCLUDED -> tooltip.add(Component.translatable("gui.nocturna.skill_tree.status.excluded")
                    .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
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

        if (SkillService.isAbilityExcluded(archetypeId, prog, def.id())) {
            return NodeStatus.EXCLUDED;
        }

        if (!def.parents().isEmpty()) {
            if (def.parentRequirement() == ParentRequirement.ALL) {
                boolean allParentsUnlocked = def.parents().stream().allMatch(prog::hasAbility);
                if (!allParentsUnlocked) {
                    return NodeStatus.LOCKED_PARENTS;
                }
            } else {
                // ANY
                boolean anyParentUnlocked = def.parents().stream().anyMatch(prog::hasAbility);
                if (!anyParentUnlocked) {
                    return NodeStatus.LOCKED_PARENTS;
                }
            }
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
