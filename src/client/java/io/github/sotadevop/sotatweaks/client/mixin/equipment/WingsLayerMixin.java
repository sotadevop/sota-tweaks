package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Equipment Slots: draws the wings of the elytra slot's item.
 *
 * <p>Vanilla's wings layer only looks at the chest item. After it has run normally, it runs a
 * second time with the elytra slot's item put in the chest field of the render state, then the
 * real chest item is put back. That way the wings use vanilla's own model, texture, cape texture
 * and enchantment glint. Skipped if the chest item has wings of its own (an elytra worn normally).
 */
@Mixin(WingsLayer.class)
public abstract class WingsLayerMixin {
	@WrapMethod(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V")
	private void sotatweaks$drawElytraSlotWings(PoseStack poseStack, SubmitNodeCollector collector, int light,
			HumanoidRenderState state, float yRot, float xRot, Operation<Void> original) {
		original.call(poseStack, collector, light, state, yRot, xRot);

		ItemStack wings = ((FabricRenderState) state).getDataOrDefault(EquipmentSlotsClient.WINGS, ItemStack.EMPTY);
		ItemStack chest = state.chestEquipment;
		if (wings.isEmpty() || chest.has(DataComponents.GLIDER)) {
			return;
		}
		state.chestEquipment = wings;
		try {
			original.call(poseStack, collector, light, state, yRot, xRot);
		} finally {
			state.chestEquipment = chest;
		}
	}
}
