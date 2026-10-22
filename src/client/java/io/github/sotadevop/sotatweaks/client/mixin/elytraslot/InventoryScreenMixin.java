package io.github.sotadevop.sotatweaks.client.mixin.elytraslot;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig.ElytraSlot.Position;
import io.github.sotadevop.sotatweaks.client.elytraslot.ElytraSlotClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Elytra Slot in the survival inventory: picks the slot's position each time the screen opens
 * (so changing the setting or the resource packs applies right away) and draws its frame.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
	@Inject(method = "init", at = @At("TAIL"))
	private void sotatweaks$placeElytraSlot(CallbackInfo ci) {
		Slot slot = ElytraSlotClient.activeSlot(((InventoryScreen) (Object) this).getMenu());
		if (slot == null) {
			return;
		}
		boolean aboveArmor = ElytraSlotClient.layout() == Position.ABOVE_ARMOR;
		((SlotAccessor) slot).sotatweaks$setX(aboveArmor ? ElytraSlotClient.ABOVE_ARMOR_X : ElytraSlotClient.NEXT_TO_OFFHAND_X);
		((SlotAccessor) slot).sotatweaks$setY(aboveArmor ? ElytraSlotClient.ABOVE_ARMOR_Y : ElytraSlotClient.NEXT_TO_OFFHAND_Y);
	}

	/** Drawn before the player model, so the model stays in front if it reaches into the frame. */
	@Inject(method = "extractBackground", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIIFFFLnet/minecraft/world/entity/LivingEntity;)V"))
	private void sotatweaks$drawElytraSlotFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
			CallbackInfo ci) {
		InventoryScreen screen = (InventoryScreen) (Object) this;
		Slot slot = ElytraSlotClient.activeSlot(screen.getMenu());
		if (slot != null) {
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
			ElytraSlotClient.drawSurvivalFrame(graphics, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(), slot);
		}
	}
}
