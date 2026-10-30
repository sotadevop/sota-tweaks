package io.github.sotadevop.sotatweaks.mixin.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Backpack as part of the inventory: the recipe book counts what is in the worn backpack. */
@Mixin(Inventory.class)
public abstract class InventoryStackedContentsMixin {
	@Shadow @Final public net.minecraft.world.entity.player.Player player;

	@Inject(method = "fillStackedContents", at = @At("TAIL"))
	private void sotatweaks$countBackpack(StackedItemContents contents, CallbackInfo ci) {
		BackpackContainer container = Backpack.worn(this.player) ? Backpack.container(this.player) : null;
		if (container == null) {
			return;
		}
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty()) {
				contents.accountSimpleStack(stack);
			}
		}
	}
}
