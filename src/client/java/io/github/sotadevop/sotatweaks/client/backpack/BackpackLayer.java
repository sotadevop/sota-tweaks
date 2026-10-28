package io.github.sotadevop.sotatweaks.client.backpack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * Backpack: draws the worn backpack on the player's back, using the backpack item's 3D model.
 * Hidden while an elytra is worn (in the chest slot or the elytra slot): both sit on the back.
 */
public class BackpackLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
	/** The worn backpack, prepared for drawing; set each frame in the player's render state. */
	public static final RenderStateDataKey<ItemStackRenderState> BACKPACK = RenderStateDataKey.create(() -> "sotatweaks:backpack");

	/**
	 * Position on the body in model pixels: centered, a bit above the middle of the back, far enough
	 * out to clear a chestplate (+z is the back in model space).
	 */
	private static final float Y = 5.5f;
	private static final float Z = 4.8f;
	private static final float SCALE = 0.55f;

	public BackpackLayer(RenderLayerParent<S, M> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		FabricRenderState data = (FabricRenderState) state;
		ItemStackRenderState item = data.getData(BACKPACK);
		if (item == null || item.isEmpty() || state.chestEquipment.has(DataComponents.GLIDER)
				|| !data.getDataOrDefault(EquipmentSlotsClient.WINGS, ItemStack.EMPTY).isEmpty()) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().body.translateAndRotate(poseStack);
		poseStack.translate(0f, Y / 16f, Z / 16f);
		// Model space has y pointing down; turned so the item model stands upright.
		poseStack.mulPose(Axis.ZP.rotationDegrees(180f));
		poseStack.scale(SCALE, SCALE, SCALE);
		item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}
}
