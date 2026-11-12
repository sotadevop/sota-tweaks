package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The creative inventory tab.
 *
 * <p>Equipment Slots: vanilla places the survival inventory's slots there by number and has no
 * spots for extra ones, so they are moved into a row right of the armor slots, and copies of the
 * tab's offhand frame are drawn there, so they match vanilla or a pack.
 *
 * <p>Backpack: like in the survival inventory, three rows between the main rows and the hotbar.
 * The window is drawn taller (rows copied from the tab's texture), and wherever vanilla reads the
 * window height for the bottom tabs and for "clicked outside", it reads the taller height.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
	@Shadow
	private static CreativeModeTab selectedTab;

	@Shadow
	private Slot destroyItemSlot;

	@Unique
	private static boolean sotatweaks$backpackRows() {
		return selectedTab.getType() == CreativeModeTab.Type.INVENTORY && BackpackPanel.shown();
	}

	@Inject(method = "selectTab", at = @At("TAIL"))
	private void sotatweaks$placeExtraSlots(CreativeModeTab tab, CallbackInfo ci) {
		if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
			CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
			EquipmentSlotsClient.placeCreative(screen.getMenu());
			BackpackPanel.placeCreative(screen.getMenu(), this.destroyItemSlot);
		}
	}

	/** Right after the tab's background: the backpack rows and the moved hotbar part. */
	@Inject(method = "extractBackground", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit"))
	private void sotatweaks$drawBackpackRows(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY) {
			return;
		}
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		// Every frame, so putting the backpack on or off shows or hides the rows right away.
		BackpackPanel.placeCreative(screen.getMenu(), this.destroyItemSlot);
		BackpackPanel.drawCreative(graphics, selectedTab.getBackgroundTexture(), pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(),
				pos.sotatweaks$imageWidth(), pos.sotatweaks$imageHeight());
	}

	/** The bottom tabs sit under the taller window, and clicks on the extra rows are inside it. */
	@ModifyExpressionValue(method = {"getTabY", "extractTabButton", "hasClickedOutside"},
			at = @At(value = "FIELD", target = "imageHeight:I"))
	private int sotatweaks$tallerWindow(int imageHeight) {
		return sotatweaks$backpackRows() ? imageHeight + BackpackPanel.EXTRA_HEIGHT : imageHeight;
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sotatweaks$drawExtraSlotFrames(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
			CallbackInfo ci) {
		if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY) {
			return;
		}
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		EquipmentSlotsClient.drawCreativeFrames(graphics, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(),
				EquipmentSlotsClient.shownSlots(screen.getMenu()));
	}
}
