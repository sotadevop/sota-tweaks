package io.github.sotadevop.sotatweaks.client.mixin.elytraslot;

import io.github.sotadevop.sotatweaks.client.elytraslot.ElytraSlotClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Elytra Slot: draws the slot's frame in the survival inventory, above the offhand slot. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sotatweaks$drawElytraSlotFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
			CallbackInfo ci) {
		InventoryScreen screen = (InventoryScreen) (Object) this;
		Slot slot = ElytraSlotClient.activeSlot(screen.getMenu());
		if (slot != null) {
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
			ElytraSlotClient.drawSlotFrame(graphics, pos.sotatweaks$leftPos() + slot.x, pos.sotatweaks$topPos() + slot.y);
		}
	}
}
