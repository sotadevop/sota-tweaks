package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.AbstractMountInventoryScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backpack: draws the backpack section after each screen's own background and places its slots
 * (every frame, so it follows the recipe book and a backpack put on while the screen is open).
 */
@Mixin({InventoryScreen.class, ContainerScreen.class, ShulkerBoxScreen.class, CraftingScreen.class, AbstractFurnaceScreen.class,
		BrewingStandScreen.class, CartographyTableScreen.class, CrafterScreen.class, DispenserScreen.class, EnchantmentScreen.class,
		GrindstoneScreen.class, HopperScreen.class, LoomScreen.class, StonecutterScreen.class, ItemCombinerScreen.class,
		AbstractMountInventoryScreen.class, BeaconScreen.class, MerchantScreen.class})
public abstract class ContainerBackgroundMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"), require = 0)
	private void sotatweaks$drawBackpack(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		BackpackScreen layout = (BackpackScreen) screen;
		BackpackPanel.Spec spec = layout.sotatweaks$backpackSpec();
		if (spec == null) {
			return;
		}
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		boolean below = layout.sotatweaks$backpackBelow();
		boolean preferLeft = layout.sotatweaks$preferLeft();
		BackpackPanel.place(screen.getMenu(), below, screen.width, pos.sotatweaks$leftPos(), pos.sotatweaks$imageWidth(), preferLeft);
		// Below: drawn even if the backpack came off meanwhile, since the hotbar stays moved down.
		if (below || BackpackPanel.shown()) {
			BackpackPanel.draw(graphics, spec, screen.getMenu(), below, screen.width, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(),
					pos.sotatweaks$imageWidth(), mouseX, mouseY, preferLeft);
		}
	}
}
