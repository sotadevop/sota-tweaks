package io.github.sotadevop.sotatweaks.mixin.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Backpack: what doesn't fit into the inventory goes into the worn backpack. Inventory.add is what
 * picking up items (and /give, crafting results, ...) uses; slot -1 means "anywhere".
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
	@Shadow @Final public Player player;

	@Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
	private void sotatweaks$overflowIntoBackpack(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (slot != -1 || stack.isEmpty() || !(this.player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		int before = stack.getCount();
		Backpack.insert(serverPlayer, stack);
		if (stack.getCount() < before) {
			cir.setReturnValue(true);
		}
	}
}
