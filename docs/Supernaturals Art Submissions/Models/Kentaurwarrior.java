//Paste this code into your mod.

import org.lwjgl.opengl.GL11;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;

public class geometry.villager extends ModelBase {
	private final ModelRenderer Body;
	private final ModelRenderer TailA;
	private final ModelRenderer TailB;
	private final ModelRenderer TailC;
	private final ModelRenderer Leg1A;
	private final ModelRenderer Leg1B;
	private final ModelRenderer Leg1C;
	private final ModelRenderer Leg2A;
	private final ModelRenderer Leg2B;
	private final ModelRenderer Leg2C;
	private final ModelRenderer Leg3A;
	private final ModelRenderer Leg3B;
	private final ModelRenderer Leg3C;
	private final ModelRenderer Leg4A;
	private final ModelRenderer Leg4B;
	private final ModelRenderer Leg4C;
	private final ModelRenderer head;
	private final ModelRenderer nose;
	private final ModelRenderer body;
	private final ModelRenderer arms;
	private final ModelRenderer weapon;
	private final ModelRenderer shield;

	public geometry.villager() {
		textureWidth = 128;
		textureHeight = 128;

		Body = new ModelRenderer(this);
		Body.setRotationPoint(0.0F, 11.0F, 9.0F);
		Body.cubeList.add(new ModelBox(Body, 0, 0, -5.0F, -8.0F, -19.0F, 10, 10, 24, 0.0F, false));

		TailA = new ModelRenderer(this);
		TailA.setRotationPoint(0.0F, 3.0F, 14.0F);
		setRotationAngle(TailA, -1.1345F, 0.0F, 0.0F);
		TailA.cubeList.add(new ModelBox(TailA, 13, 0, -1.0F, -1.0F, 0.0F, 2, 2, 3, 0.0F, false));

		TailB = new ModelRenderer(this);
		TailB.setRotationPoint(0.0F, 3.0F, 14.0F);
		setRotationAngle(TailB, -1.1345F, 0.0F, 0.0F);
		TailB.cubeList.add(new ModelBox(TailB, 45, 50, -1.5F, -2.0F, 3.0F, 3, 4, 7, 0.0F, false));

		TailC = new ModelRenderer(this);
		TailC.setRotationPoint(0.0F, 3.0F, 14.0F);
		setRotationAngle(TailC, -1.4022F, 0.0F, 0.0F);
		TailC.cubeList.add(new ModelBox(TailC, 25, 50, -1.5F, -4.5F, 9.0F, 3, 4, 7, 0.0F, false));

		Leg1A = new ModelRenderer(this);
		Leg1A.setRotationPoint(-4.0F, 9.0F, 11.0F);
		Leg1A.cubeList.add(new ModelBox(Leg1A, 44, 0, -1.5F, -2.0F, -2.5F, 4, 9, 5, 0.0F, false));

		Leg1B = new ModelRenderer(this);
		Leg1B.setRotationPoint(-4.0F, 16.0F, 11.0F);
		Leg1B.cubeList.add(new ModelBox(Leg1B, 28, 61, -1.0F, 0.0F, -1.5F, 3, 5, 3, 0.0F, false));

		Leg1C = new ModelRenderer(this);
		Leg1C.setRotationPoint(-4.0F, 16.0F, 11.0F);
		Leg1C.cubeList.add(new ModelBox(Leg1C, 0, 14, -1.5F, 5.1F, -2.0F, 4, 3, 4, 0.0F, false));

		Leg2A = new ModelRenderer(this);
		Leg2A.setRotationPoint(4.0F, 9.0F, 11.0F);
		Leg2A.cubeList.add(new ModelBox(Leg2A, 0, 0, -2.5F, -2.0F, -2.5F, 4, 9, 5, 0.0F, false));

		Leg2B = new ModelRenderer(this);
		Leg2B.setRotationPoint(4.0F, 16.0F, 11.0F);
		Leg2B.cubeList.add(new ModelBox(Leg2B, 58, 47, -2.0F, 0.0F, -1.5F, 3, 5, 3, 0.0F, false));

		Leg2C = new ModelRenderer(this);
		Leg2C.setRotationPoint(4.0F, 16.0F, 11.0F);
		Leg2C.cubeList.add(new ModelBox(Leg2C, 0, 14, -2.5F, 5.1F, -2.0F, 4, 3, 4, 0.0F, false));

		Leg3A = new ModelRenderer(this);
		Leg3A.setRotationPoint(-4.0F, 9.0F, -8.0F);
		Leg3A.cubeList.add(new ModelBox(Leg3A, 60, 34, -1.1F, -1.0F, -2.1F, 3, 8, 4, 0.0F, false));

		Leg3B = new ModelRenderer(this);
		Leg3B.setRotationPoint(-4.0F, 16.0F, -8.0F);
		Leg3B.cubeList.add(new ModelBox(Leg3B, 16, 58, -1.1F, 0.0F, -1.6F, 3, 5, 3, 0.0F, false));

		Leg3C = new ModelRenderer(this);
		Leg3C.setRotationPoint(-4.0F, 16.0F, -8.0F);
		Leg3C.cubeList.add(new ModelBox(Leg3C, 0, 14, -1.6F, 5.1F, -2.1F, 4, 3, 4, 0.0F, false));

		Leg4A = new ModelRenderer(this);
		Leg4A.setRotationPoint(4.0F, 9.0F, -8.0F);
		Leg4A.cubeList.add(new ModelBox(Leg4A, 58, 10, -1.9F, -1.0F, -2.1F, 3, 8, 4, 0.0F, false));

		Leg4B = new ModelRenderer(this);
		Leg4B.setRotationPoint(4.0F, 16.0F, -8.0F);
		Leg4B.cubeList.add(new ModelBox(Leg4B, 44, 14, -1.9F, 0.0F, -1.6F, 3, 5, 3, 0.0F, false));

		Leg4C = new ModelRenderer(this);
		Leg4C.setRotationPoint(4.0F, 16.0F, -8.0F);
		Leg4C.cubeList.add(new ModelBox(Leg4C, 0, 14, -2.4F, 5.1F, -2.1F, 4, 3, 4, 0.0F, false));

		head = new ModelRenderer(this);
		head.setRotationPoint(0.0F, 0.0F, 0.0F);
		head.cubeList.add(new ModelBox(head, 0, 34, -4.0F, -17.5F, -10.0F, 8, 10, 8, 0.0F, false));

		nose = new ModelRenderer(this);
		nose.setRotationPoint(0.0F, -2.0F, 0.0F);
		nose.cubeList.add(new ModelBox(nose, 0, 34, -1.0F, -9.5F, -12.0F, 2, 4, 2, 0.0F, false));

		body = new ModelRenderer(this);
		body.setRotationPoint(0.0F, 0.0F, 0.0F);
		body.cubeList.add(new ModelBox(body, 32, 34, -4.0F, -7.0F, -9.0F, 8, 10, 6, 0.5F, false));

		arms = new ModelRenderer(this);
		arms.setRotationPoint(0.0F, 2.0F, 0.0F);
		arms.cubeList.add(new ModelBox(arms, 0, 52, -8.0F, -9.0F, -8.0F, 4, 9, 4, 0.0F, false));
		arms.cubeList.add(new ModelBox(arms, 0, 52, 4.0F, -9.0F, -8.0F, 4, 9, 4, 0.0F, false));

		weapon = new ModelRenderer(this);
		weapon.setRotationPoint(0.0F, 24.0F, 0.0F);
		setRotationAngle(weapon, -0.6109F, 0.0F, 0.0F);
		weapon.cubeList.add(new ModelBox(weapon, 62, 72, -6.0F, -14.0F, -12.0F, 1, 2, 12, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 0, 0, -6.0F, -13.5F, 0.0F, 1, 1, 1, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 68, 88, -6.0F, -14.0F, -16.0F, 1, 2, 4, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 80, 89, -6.5F, -14.0F, -18.0F, 2, 2, 2, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 69, 96, -8.0F, -14.0F, -13.0F, 2, 2, 1, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 76, 96, -9.0F, -14.0F, -14.0F, 1, 2, 1, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 62, 96, -8.0F, -15.0F, -14.0F, 3, 1, 1, 0.0F, false));
		weapon.cubeList.add(new ModelBox(weapon, 62, 96, -8.0F, -12.0F, -14.0F, 3, 1, 1, 0.0F, false));

		shield = new ModelRenderer(this);
		shield.setRotationPoint(0.0F, 24.0F, 0.0F);
		setRotationAngle(shield, 0.0F, 1.5708F, 0.0F);
		shield.cubeList.add(new ModelBox(shield, 9, 104, -8.5F, -24.0F, 5.25F, 9, 9, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 0, 0, -5.5F, -21.0F, 6.0F, 3, 3, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 25, 92, -7.0F, -14.5F, 5.25F, 6, 1, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 40, 107, -7.0F, -25.0F, 5.25F, 6, 1, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 9, 88, -10.0F, -22.5F, 5.25F, 1, 6, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 2, 106, 0.5F, -22.5F, 5.25F, 1, 6, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 27, 98, -2.5F, -19.0F, 4.5F, 1, 1, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 29, 101, -7.0F, -19.0F, 4.5F, 1, 1, 1, 0.0F, false));
		shield.cubeList.add(new ModelBox(shield, 23, 97, -5.5F, -19.0F, 3.0F, 3, 1, 1, 0.0F, false));
	}

	@Override
	public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
		Body.render(f5);
		TailA.render(f5);
		TailB.render(f5);
		TailC.render(f5);
		Leg1A.render(f5);
		Leg1B.render(f5);
		Leg1C.render(f5);
		Leg2A.render(f5);
		Leg2B.render(f5);
		Leg2C.render(f5);
		Leg3A.render(f5);
		Leg3B.render(f5);
		Leg3C.render(f5);
		Leg4A.render(f5);
		Leg4B.render(f5);
		Leg4C.render(f5);
		head.render(f5);
		nose.render(f5);
		body.render(f5);
		arms.render(f5);
		weapon.render(f5);
		shield.render(f5);
	}
	public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
		modelRenderer.rotateAngleX = x;
		modelRenderer.rotateAngleY = y;
		modelRenderer.rotateAngleZ = z;
	}
}