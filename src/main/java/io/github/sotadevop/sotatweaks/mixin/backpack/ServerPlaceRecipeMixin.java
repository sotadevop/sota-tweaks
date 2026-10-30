package io.github.sotadevop.sotatweaks.mixin.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import net.minecraft.core.Holder;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Backpack as part of the inventory: when the recipe book fills the crafting grid and the inventory
 * has no more of an ingredient, it takes it from the worn backpack, like vanilla takes it from an
 * inventory slot.
 */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin {
	@Shadow @Final private Inventory inventory;

	@Inject(method = "moveItemToGrid", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$fromBackpack(Slot slot, Holder<Item> item, int count, CallbackInfoReturnable<Integer> cir) {
		ItemStack inGrid = slot.getItem();
		if (this.inventory.findSlotMatchingCraftingIngredient(item, inGrid) != -1) {
			return;
		}
		ItemStack source = Backpack.find(this.inventory.player, stack -> stack.is(item)
				&& (inGrid.isEmpty() || ItemStack.isSameItemSameComponents(stack, inGrid)));
		if (source.isEmpty()) {
			return;
		}
		int taken = Math.min(count, source.getCount());
		ItemStack moved = source.split(taken);
		if (inGrid.isEmpty()) {
			slot.set(moved);
		} else {
			inGrid.grow(taken);
		}
		Backpack.changed(this.inventory.player);
		cir.setReturnValue(count - taken);
	}
}
