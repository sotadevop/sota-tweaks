package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Screens that work out "clicked outside the window" on their own (recipe book screens, the loom):
 * a click on the equipment slots above the armor or on the backpack is not outside (vanilla would
 * drop the carried item).
 */
@Mixin({AbstractRecipeBookScreen.class, LoomScreen.class})
public abstract class AbstractRecipeBookScreenMixin {
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean sotatweaks$extraSlotsAreInside(boolean outside, double mouseX, double mouseY, int left, int top) {
		if (!outside) {
			return false;
		}
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		double x = mouseX - pos.sotatweaks$leftPos();
		double y = mouseY - pos.sotatweaks$topPos();
		if (screen instanceof InventoryScreen
				&& EquipmentSlotsClient.isOverShownSlot(EquipmentSlotsClient.shownSlots(screen.getMenu()), x, y)) {
			return false;
		}
		return !((BackpackScreen) screen).sotatweaks$isOnBackpack(x, y);
	}
}
