package io.github.sotadevop.sotatweaks.mixin.elytraslot;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.stream.Stream;

/**
 * Elytra Slot: gliding with the elytra slot.
 *
 * <p>In 26.3, {@code canGlide} decides whether a player can start and keep gliding by checking every
 * equipment slot for an item with the "glider" component. The elytra slot is not one of those
 * slots, so it is added here. {@code updateFallFlying} picks one random gliding item every second
 * and wears it by one point; the elytra slot takes part in that draw.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@ModifyReturnValue(method = "canGlide", at = @At("RETURN"))
	private boolean sotatweaks$glideWithElytraSlot(boolean canGlide) {
		if (canGlide || !((Object) this instanceof Player player) || !ElytraSlot.canGlideWith(player)) {
			return canGlide;
		}
		// The same conditions vanilla checks before looking at the equipment.
		return !player.onGround() && !player.isPassenger() && !player.hasEffect(MobEffects.LEVITATION);
	}

	/**
	 * Adds the elytra slot to the random draw. When it is picked, it is worn here and the vanilla
	 * wear call below is skipped. If no vanilla slot glides at all, the list would be empty and
	 * vanilla's random pick would crash, so a placeholder slot is returned; its wear call is skipped.
	 */
	@WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
	private List<EquipmentSlot> sotatweaks$includeElytraSlot(Stream<EquipmentSlot> stream, Operation<List<EquipmentSlot>> original,
			@Share("elytraSlotWorn") LocalBooleanRef elytraSlotWorn) {
		List<EquipmentSlot> slots = original.call(stream);
		if ((Object) this instanceof ServerPlayer player && ElytraSlot.canGlideWith(player)
				&& (slots.isEmpty() || player.getRandom().nextInt(slots.size() + 1) == slots.size())) {
			ElytraSlot.wear(player);
			elytraSlotWorn.set(true);
			return slots.isEmpty() ? List.of(EquipmentSlot.CHEST) : slots;
		}
		return slots;
	}

	@WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
	private void sotatweaks$skipIfElytraSlotWorn(ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot,
			Operation<Void> original, @Share("elytraSlotWorn") LocalBooleanRef elytraSlotWorn) {
		if (!elytraSlotWorn.get()) {
			original.call(stack, amount, entity, slot);
		}
	}
}
