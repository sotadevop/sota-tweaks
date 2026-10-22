package io.github.sotadevop.sotatweaks.mixin.elytraslot;

import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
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
 * Elytra Slot: right-clicking an elytra in your hand puts it into the empty elytra slot instead of
 * swapping it with your chestplate. If the elytra slot is already full, vanilla behavior applies.
 */
@Mixin(Equippable.class)
public abstract class EquippableMixin {
	@Inject(method = "swapWithEquipmentSlot", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$equipIntoElytraSlot(ItemStack stack, Player player, CallbackInfoReturnable<InteractionResult> cir) {
		if (!ElytraSlot.enabled() || !ElytraSlot.fits(stack) || !ElytraSlot.get(player).isEmpty()) {
			return;
		}
		// Both sides take the item from the hand (the client predicts it); only the server stores it.
		ItemStack one = stack.consumeAndReturn(1, player);
		if (player instanceof ServerPlayer serverPlayer) {
			ElytraSlot.set(serverPlayer, one);
			Equippable equippable = (Equippable) (Object) this;
			serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
					equippable.equipSound(), SoundSource.PLAYERS, 1.0f, 1.0f);
		}
		cir.setReturnValue(InteractionResult.SUCCESS.heldItemTransformedTo(stack));
	}
}
