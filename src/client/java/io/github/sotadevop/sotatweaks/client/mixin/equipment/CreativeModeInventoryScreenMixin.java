package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Equipment Slots in the creative inventory tab. Vanilla places the survival inventory's slots
 * there by number and has no spots for extra ones, so they are moved into a row right of the armor
 * slots, and copies of the tab's offhand frame are drawn there, so they match vanilla or a pack.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
	@Shadow
	private static CreativeModeTab selectedTab;

	@Inject(method = "selectTab", at = @At("TAIL"))
	private void sotatweaks$placeExtraSlots(CreativeModeTab tab, CallbackInfo ci) {
		if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
			EquipmentSlotsClient.placeCreative(((CreativeModeInventoryScreen) (Object) this).getMenu());
		}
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
