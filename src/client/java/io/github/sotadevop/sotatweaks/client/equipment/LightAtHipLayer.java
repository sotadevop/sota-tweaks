package io.github.sotadevop.sotatweaks.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Equipment Slots: draws the light slot's torch or lantern on the front of the belt, right side.
 * It follows the body (bending, sneaking, swimming) because it is placed relative to the body part.
 */
public class LightAtHipLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	/** The light slot's item, prepared for drawing; set each frame in the player's render state. */
	public static final RenderStateDataKey<ItemStackRenderState> LIGHT = RenderStateDataKey.create(() -> "sotatweaks:light_slot");

	/**
	 * Position on the body in model pixels: right of center, hanging from the belt, in front of the
	 * body far enough to stay in front of a chestplate (armor is drawn about 1 pixel larger).
	 */
	private static final float X = -2.5f;
	private static final float Y = 12.5f;
	private static final float Z = -3.6f;
	private static final float SCALE = 0.6f;

	public LightAtHipLayer(RenderLayerParent<S, M> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		ItemStackRenderState item = ((FabricRenderState) state).getData(LIGHT);
		if (item == null || item.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(X / 16f, Y / 16f, Z / 16f);
		// Model space has y pointing down; without this turn the item hangs upside down.
		poseStack.mulPose(Axis.ZP.rotationDegrees(180f));
		poseStack.scale(SCALE, SCALE, SCALE);
		item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
