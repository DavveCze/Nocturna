package cz.wolfyr.nocturna.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

/**
 * GeckoLib 5 GeoModel for Werewolf Dire Form.
 */
public class DireFormModel extends GeoModel<DireFormAnimatable> {
    public static final Identifier MODEL = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_beast");
    public static final Identifier ANIMATIONS = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_beast");
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/werewolf/werewolf_beast_base.png");
    public static final DataTicket<Identifier> FUR_TEXTURE = DataTicket.create("dire_fur_texture", Identifier.class);

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        if (renderState != null && renderState.hasGeckolibData(FUR_TEXTURE)) {
            Identifier custom = renderState.getGeckolibData(FUR_TEXTURE);
            if (custom != null) {
                return custom;
            }
        }
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(DireFormAnimatable animatable) {
        return ANIMATIONS;
    }
}
