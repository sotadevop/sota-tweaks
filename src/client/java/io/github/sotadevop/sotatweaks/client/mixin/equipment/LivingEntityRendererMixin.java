package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Equipment Slots: the head item read for blocks worn on the head (carved pumpkins, mob heads).
 * Same swap as {@link HumanoidMobRendererMixin}.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@WrapOperation(
			method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;")
	)
	private ItemStack sotatweaks$showHeadgear(LivingEntity entity, EquipmentSlot slot, Operation<ItemStack> original) {
		return EquipmentSlotsClient.headItemToDraw(entity, slot, original.call(entity, slot));
	}
}
