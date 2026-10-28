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
 * Equipment Slots: draws an item hanging from the front of the belt: the light slot's torch or
 * lantern on the right hip, the totem on the left hip. It follows the body (bending, sneaking,
 * swimming) because it is placed relative to the body part.
 */
public class LightAtHipLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	/** The light slot's item, prepared for drawing; set each frame in the player's render state. */
	public static final RenderStateDataKey<ItemStackRenderState> LIGHT = RenderStateDataKey.create(() -> "sotatweaks:light_slot");
	/** The totem slot's item, for the left hip. */
	public static final RenderStateDataKey<ItemStackRenderState> TOTEM = RenderStateDataKey.create(() -> "sotatweaks:totem_slot");

	/** Right hip (the light) and left hip (the totem), in model pixels. */
	public static final float RIGHT = -2.5f;
	public static final float LEFT = 2.5f;

	/**
	 * Position on the body in model pixels: right of center, hanging from the belt, in front of the
	 * body far enough to stay in front of a chestplate (armor is drawn about 1 pixel larger).
	 */
	private static final float Y = 12.5f;
	private static final float Z = -3.6f;
	private static final float SCALE = 0.6f;

	private final RenderStateDataKey<ItemStackRenderState> key;
	private final float x;

	public LightAtHipLayer(RenderLayerParent<S, M> parent, RenderStateDataKey<ItemStackRenderState> key, float x) {
		super(parent);
		this.key = key;
		this.x = x;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		ItemStackRenderState item = ((FabricRenderState) state).getData(this.key);
		if (item == null || item.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(this.x / 16f, Y / 16f, Z / 16f);
		// Model space has y pointing down; without this turn the item hangs upside down.
		poseStack.rotateDegrees(Axis.ZP, 180f);
		poseStack.scale(SCALE, SCALE, SCALE);
		item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
