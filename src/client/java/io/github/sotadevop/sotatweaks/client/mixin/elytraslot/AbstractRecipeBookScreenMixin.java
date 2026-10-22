package io.github.sotadevop.sotatweaks.client.mixin.elytraslot;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.client.elytraslot.ElytraSlotClient;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Elytra Slot: above the armor the slot sits outside the inventory window, and vanilla treats a
 * click outside the window as "drop the carried item". A click on the slot is not outside.
 */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean sotatweaks$elytraSlotIsInside(boolean outside, double mouseX, double mouseY, int left, int top) {
		if (!outside || !((Object) this instanceof InventoryScreen screen)) {
			return outside;
		}
		Slot slot = ElytraSlotClient.activeSlot(screen.getMenu());
		if (slot == null) {
			return true;
		}
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		double x = mouseX - pos.sotatweaks$leftPos() - slot.x;
		double y = mouseY - pos.sotatweaks$topPos() - slot.y;
		return !(x >= -1 && x < 17 && y >= -1 && y < 17);
	}
}
