package io.github.sotadevop.sotatweaks.mixin.equipment;

import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlots;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Equipment Slots: right-clicking an elytra or a headgear item in your hand puts it into its empty
 * extra slot instead of swapping it with your chestplate or helmet. If that slot is full, vanilla
 * behavior applies.
 */
@Mixin(Equippable.class)
public abstract class EquippableMixin {
	@Inject(method = "swapWithEquipmentSlot", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$equipIntoExtraSlot(ItemStack stack, Player player, CallbackInfoReturnable<InteractionResult> cir) {
		ExtraSlot target = ExtraSlots.freeSlotFor(player, stack);
		if (target == null) {
			return;
		}
		// Both sides take the item from the hand (the client predicts it); only the server stores it.
		ItemStack one = stack.consumeAndReturn(1, player);
		if (player instanceof ServerPlayer serverPlayer) {
			target.set(serverPlayer, one);
			Equippable equippable = (Equippable) (Object) this;
			serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
					equippable.equipSound(), SoundSource.PLAYERS, 1.0f, 1.0f);
		}
		cir.setReturnValue(InteractionResult.SUCCESS.heldItemTransformedTo(stack));
	}
}
