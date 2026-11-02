package io.github.sotadevop.sotatweaks.client.mixin.shulker;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.sotadevop.sotatweaks.client.shulker.ShulkerBoxesClient;
import io.github.sotadevop.sotatweaks.client.shulker.ShulkerOpenerScreen;
import io.github.sotadevop.sotatweaks.shulker.ShulkerBoxes;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Right-clicking a shulker box in the inventory screen opens it; closing it leads back to the
 * inventory. Only with an empty cursor, so right-click still picks up boxes while carrying items.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements ShulkerOpenerScreen {
	@Shadow protected Slot hoveredSlot;
	@Shadow @Final protected AbstractContainerMenu menu;

	@Unique private boolean sotatweaks$returnToInventory;

	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Override
	public boolean sotatweaks$openShulker(int button) {
		if (button != InputConstants.MOUSE_BUTTON_RIGHT || !((Object) this instanceof InventoryScreen)
				|| this.hoveredSlot == null || !(this.hoveredSlot.container instanceof Inventory)
				|| !this.menu.getCarried().isEmpty() || !ShulkerBoxes.canOpen(this.hoveredSlot.getItem())) {
			return false;
		}
		ShulkerBoxesClient.openFromInventory(this.hoveredSlot.getContainerSlot());
		return true;
	}

	@Inject(method = "init", at = @At("HEAD"))
	private void sotatweaks$rememberOrigin(CallbackInfo ci) {
		if ((Object) this instanceof ShulkerBoxScreen && !this.sotatweaks$returnToInventory) {
			this.sotatweaks$returnToInventory = ShulkerBoxesClient.takeReturnToInventory();
		}
	}

	@Inject(method = "onClose", at = @At("TAIL"))
	private void sotatweaks$backToInventory(CallbackInfo ci) {
		if (this.sotatweaks$returnToInventory && this.minecraft != null && this.minecraft.player != null) {
			this.minecraft.setScreenAndShow(new InventoryScreen(this.minecraft.player));
		}
	}
}
