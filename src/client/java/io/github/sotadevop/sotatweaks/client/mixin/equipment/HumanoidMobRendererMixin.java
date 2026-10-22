package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Equipment Slots: a player with something in the headgear slot is drawn wearing it instead of the
 * helmet. This is the head item read for the humanoid equipment (a turtle shell is drawn like
 * armor). Only what the renderer reads is swapped; the helmet stays in its slot and keeps
 * protecting. See also {@link LivingEntityRendererMixin} for pumpkins and mob heads.
 */
@Mixin(HumanoidMobRenderer.class)
public abstract class HumanoidMobRendererMixin {
	@WrapOperation(method = "getEquipmentIfRenderable", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack sotatweaks$showHeadgear(LivingEntity entity, EquipmentSlot slot, Operation<ItemStack> original) {
		return EquipmentSlotsClient.headItemToDraw(entity, slot, original.call(entity, slot));
	}
}
