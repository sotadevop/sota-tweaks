package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Backpack: vanilla places the recipe book button from the screen's middle, not from the window.
 * When the window moved up for the backpack panel, the button moves up with it.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
	private static final int WINDOW_HEIGHT = 166;

	@ModifyReturnValue(method = "getRecipeBookButtonPosition", at = @At("RETURN"))
	private ScreenPosition sotatweaks$followWindow(ScreenPosition position) {
		InventoryScreen screen = (InventoryScreen) (Object) this;
		int vanillaTop = (screen.height - WINDOW_HEIGHT) / 2;
		int shift = vanillaTop - ((AbstractContainerScreenAccessor) screen).sotatweaks$topPos();
		return shift > 0 ? new ScreenPosition(position.x(), position.y() - shift) : position;
	}
}
