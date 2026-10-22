package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Equipment Slots: vanilla hides the cape while wings are worn (the wings show the cape's texture
 * instead). Does the same for wings from the elytra slot, so the cape doesn't poke through them.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
	@WrapMethod(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V")
	private void sotatweaks$hideCapeUnderWings(PoseStack poseStack, SubmitNodeCollector collector, int light,
			AvatarRenderState state, float yRot, float xRot, Operation<Void> original) {
		ItemStack wings = ((FabricRenderState) state).getDataOrDefault(EquipmentSlotsClient.WINGS, ItemStack.EMPTY);
		if (wings.isEmpty()) {
			original.call(poseStack, collector, light, state, yRot, xRot);
		}
	}
}
