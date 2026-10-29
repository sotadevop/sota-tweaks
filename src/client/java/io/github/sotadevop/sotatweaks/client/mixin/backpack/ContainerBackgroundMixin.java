package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backpack: draws the backpack section after the window's own background and places its slots
 * (every frame, so it follows the recipe book and a backpack put on while the screen is open).
 */
@Mixin({InventoryScreen.class, ContainerScreen.class, ShulkerBoxScreen.class})
public abstract class ContainerBackgroundMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sotatweaks$drawBackpack(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		BackpackScreen layout = (BackpackScreen) screen;
		BackpackPanel.Spec spec = layout.sotatweaks$backpackSpec();
		if (spec == null) {
			return;
		}
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		int imageWidth = 176;
		boolean below = layout.sotatweaks$backpackBelow();
		BackpackPanel.place(screen.getMenu(), below, screen.width, pos.sotatweaks$leftPos(), imageWidth);
		// Below: drawn even if the backpack came off meanwhile, since the hotbar stays moved down.
		if (below || BackpackPanel.shown()) {
			BackpackPanel.draw(graphics, spec, screen.getMenu(), below, screen.width, pos.sotatweaks$leftPos(),
					pos.sotatweaks$topPos(), imageWidth);
		}
	}
}
