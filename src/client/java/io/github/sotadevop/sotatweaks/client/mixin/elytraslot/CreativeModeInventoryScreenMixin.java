package io.github.sotadevop.sotatweaks.client.mixin.elytraslot;

import io.github.sotadevop.sotatweaks.client.elytraslot.ElytraSlotClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Elytra Slot in the creative inventory tab. Vanilla places the survival inventory's slots there
 * by number and has no spot for an extra one, so the elytra slot is moved to the free space right
 * of the armor slots (mirroring the offhand slot on the left), and a copy of the offhand slot's
 * frame from the active texture is drawn there, so it matches vanilla or a resource pack.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
	private static final int CREATIVE_X = 127;
	private static final int CREATIVE_Y = 20;

	@Shadow
	private static CreativeModeTab selectedTab;

	@Inject(method = "selectTab", at = @At("TAIL"))
	private void sotatweaks$placeElytraSlot(CreativeModeTab tab, CallbackInfo ci) {
		if (tab.getType() != CreativeModeTab.Type.INVENTORY) {
			return;
		}
		Slot slot = ElytraSlotClient.activeSlot(((CreativeModeInventoryScreen) (Object) this).getMenu());
		if (slot != null) {
			((SlotAccessor) slot).sotatweaks$setX(CREATIVE_X);
			((SlotAccessor) slot).sotatweaks$setY(CREATIVE_Y);
		}
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sotatweaks$drawElytraSlotFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
			CallbackInfo ci) {
		if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY) {
			return;
		}
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		if (ElytraSlotClient.activeSlot(screen.getMenu()) != null) {
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
			ElytraSlotClient.drawCreativeFrame(graphics, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(), CREATIVE_X, CREATIVE_Y);
		}
	}
}
