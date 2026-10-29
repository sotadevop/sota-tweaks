package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Equipment Slots: above the armor the slots sit outside the inventory window, and vanilla treats a
 * click outside the window as "drop the carried item". A click on one of the slots is not outside.
 */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean sotatweaks$extraSlotsAreInside(boolean outside, double mouseX, double mouseY, int left, int top) {
		if (!outside || !((Object) this instanceof InventoryScreen screen)) {
			return outside;
		}
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		double x = mouseX - pos.sotatweaks$leftPos();
		double y = mouseY - pos.sotatweaks$topPos();
		boolean onSideStrip = !((BackpackScreen) screen).sotatweaks$backpackBelow()
				&& BackpackPanel.isOverSide(screen.width, pos.sotatweaks$leftPos(), 176, x, y);
		return !EquipmentSlotsClient.isOverShownSlot(EquipmentSlotsClient.shownSlots(screen.getMenu()), x, y) && !onSideStrip;
	}
}
