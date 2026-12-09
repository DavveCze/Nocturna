//Made with Blockbench
//Paste this code into your mod.

import org.lwjgl.opengl.GL11;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;

public class  extends ModelBase {
	private final ModelRenderer body;
	private final ModelRenderer head;
	private final ModelRenderer left arm;
	private final ModelRenderer right arm;

	public () {
		textureWidth = 16;
		textureHeight = 16;

		body = new ModelRenderer(this);
		body.setRotationPoint(0.0F, 24.0F, 0.0F);
		body.cubeList.add(new ModelBox(body, 0, 0, -1.5F, -10.0F, -1.5F, 3, 4, 3, 0.0F, false));
		body.cubeList.add(new ModelBox(body, 0, 0, -0.5F, -6.0F, -0.5F, 1, 1, 1, 0.0F, false));

		head = new ModelRenderer(this);
		head.setRotationPoint(0.0F, 19.5F, 0.0F);
		head.cubeList.add(new ModelBox(head, 0, 0, -2.5F, -10.5F, -2.5F, 5, 5, 5, 0.0F, false));

		left arm = new ModelRenderer(this);
		left arm.setRotationPoint(0.0F, 24.0F, 0.0F);
		left arm.cubeList.add(new ModelBox(left arm, 0, 0, -2.5F, -10.0F, -0.5F, 1, 3, 1, 0.0F, false));

		right arm = new ModelRenderer(this);
		right arm.setRotationPoint(0.0F, 24.0F, 0.0F);
		right arm.cubeList.add(new ModelBox(right arm, 0, 0, 1.5F, -10.0F, -0.5F, 1, 3, 1, 0.0F, false));
	}

	@Override
	public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
		body.render(f5);
		head.render(f5);
		left arm.render(f5);
		right arm.render(f5);
	}
	public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
		modelRenderer.rotateAngleX = x;
		modelRenderer.rotateAngleY = y;
		modelRenderer.rotateAngleZ = z;
	}
}