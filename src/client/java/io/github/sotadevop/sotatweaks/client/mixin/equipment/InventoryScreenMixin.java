package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Equipment Slots in the survival inventory: places the slots each time the screen opens (so a
 * changed setting or resource pack applies right away) and draws their frames.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
	@Inject(method = "init", at = @At("TAIL"))
	private void sotatweaks$placeExtraSlots(CallbackInfo ci) {
		EquipmentSlotsClient.placeSurvival(((InventoryScreen) (Object) this).getMenu());
	}

	/** Drawn before the player model, so the model stays in front if it reaches into a frame. */
	@Inject(method = "extractBackground", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIIFFFLnet/minecraft/world/entity/LivingEntity;)V"))
	private void sotatweaks$drawExtraSlotFrames(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
			CallbackInfo ci) {
		InventoryScreen screen = (InventoryScreen) (Object) this;
		AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
		EquipmentSlotsClient.drawSurvivalFrames(graphics, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(),
				EquipmentSlotsClient.shownSlots(screen.getMenu()));
		BackpackPanel.update(screen.getMenu(), screen.width, screen.height, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos());
		if (BackpackPanel.shown()) {
			BackpackPanel.draw(graphics, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos());
		}
	}
}
