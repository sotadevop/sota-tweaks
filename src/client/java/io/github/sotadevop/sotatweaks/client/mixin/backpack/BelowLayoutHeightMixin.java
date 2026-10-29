package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.AbstractMountInventoryScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Backpack below: the window moves up to make room for the extra rows (its topPos changes), but
 * many vanilla screens don't use topPos for their background or their own buttons: they work out
 * the window's top again as (screen height - window height) / 2. In those methods the screen
 * height they read is adjusted so that formula gives the moved top. Nothing changes when the
 * backpack is not below.
 */
@Mixin({ContainerScreen.class, ShulkerBoxScreen.class, CraftingScreen.class, AbstractFurnaceScreen.class, BrewingStandScreen.class,
		CartographyTableScreen.class, CrafterScreen.class, DispenserScreen.class, EnchantmentScreen.class, GrindstoneScreen.class,
		HopperScreen.class, LoomScreen.class, StonecutterScreen.class, ItemCombinerScreen.class, AnvilScreen.class, SmithingScreen.class,
		AbstractMountInventoryScreen.class})
public abstract class BelowLayoutHeightMixin {
	@ModifyExpressionValue(method = {"extractBackground", "mouseClicked", "getRecipeBookButtonPosition", "extractRedstone", "hasClickedOutside",
			"subInit"},
			at = @At(value = "FIELD", target = "height:I"), require = 0)
	private int sotatweaks$movedTop(int height) {
		if (!((BackpackScreen) this).sotatweaks$backpackBelow()) {
			return height;
		}
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) this;
		return 2 * pos.sotatweaks$topPos() + pos.sotatweaks$imageHeight();
	}
}
