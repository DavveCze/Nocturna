package cz.wolfyr.nocturna.client.renderer;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/**
 * Humanoid renderer for Hunter NPCs ({@code hunter}, {@code master_hunter}, {@code camp_leader}).
 */
public class HunterRenderer extends HumanoidMobRenderer<HunterEntity, HunterRenderer.HunterRenderState, HumanoidModel<HunterRenderer.HunterRenderState>> {

    private static final Identifier[] HUNTER_TEXTURES = buildTextures("hunter/hunter", 12);
    private static final Identifier[] MASTER_HUNTER_TEXTURES = buildTextures("master_hunter/master_hunter", 8);
    private static final Identifier[] CAMP_LEADER_TEXTURES = buildTextures("camp_leader/camp_leader", 8);

    private final Identifier[] textures;

    public HunterRenderer(EntityRendererProvider.Context context, Identifier[] textures) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        this.addLayer(new HumanoidArmorLayer<>(
                this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
                context.getEquipmentRenderer()
        ));
        this.textures = textures;
    }

    private static Identifier[] buildTextures(String prefix, int count) {
        Identifier[] result = new Identifier[count];
        for (int i = 0; i < count; i++) {
            result[i] = Identifier.fromNamespaceAndPath(
                    NocturnaConstants.MODID,
                    "textures/entity/hunter/" + prefix + "_" + i + ".png"
            );
        }
        return result;
    }

    public static HunterRenderer hunter(EntityRendererProvider.Context context) {
        return new HunterRenderer(context, HUNTER_TEXTURES);
    }

    public static HunterRenderer masterHunter(EntityRendererProvider.Context context) {
        return new HunterRenderer(context, MASTER_HUNTER_TEXTURES);
    }

    public static HunterRenderer campLeader(EntityRendererProvider.Context context) {
        return new HunterRenderer(context, CAMP_LEADER_TEXTURES);
    }

    @Override
    public HunterRenderState createRenderState() {
        return new HunterRenderState();
    }

    @Override
    public void extractRenderState(HunterEntity entity, HunterRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.variant = entity.getVariant();
    }

    @Override
    public Identifier getTextureLocation(HunterRenderState state) {
        return textures[Math.floorMod(state.variant, textures.length)];
    }

    public static class HunterRenderState extends HumanoidRenderState {
        public int variant = 0;
    }
}
