package cz.wolfyr.nocturna.client.renderer;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/**
 * Humanoid renderer for Hunter NPCs ({@code hunter}, {@code master_hunter}, {@code camp_leader}).
 */
public class HunterRenderer extends HumanoidMobRenderer<HunterEntity, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {

    private static final Identifier HUNTER_TEXTURE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/hunter/hunter.png");
    private static final Identifier MASTER_HUNTER_TEXTURE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/hunter/master_hunter.png");
    private static final Identifier CAMP_LEADER_TEXTURE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/hunter/camp_leader.png");

    private final Identifier texture;

    public HunterRenderer(EntityRendererProvider.Context context, Identifier texture) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        this.texture = texture;
    }

    public static HunterRenderer hunter(EntityRendererProvider.Context context) {
        return new HunterRenderer(context, HUNTER_TEXTURE);
    }

    public static HunterRenderer masterHunter(EntityRendererProvider.Context context) {
        return new HunterRenderer(context, MASTER_HUNTER_TEXTURE);
    }

    public static HunterRenderer campLeader(EntityRendererProvider.Context context) {
        return new HunterRenderer(context, CAMP_LEADER_TEXTURE);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return texture;
    }
}
