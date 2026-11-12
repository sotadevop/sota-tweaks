package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import io.github.sotadevop.sotatweaks.backpack.SortBackpackPayload;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backpack: decides per screen whether the backpack rows go below or to the side, moves the window
 * up so the taller window is centered, and makes clicks on the backpack count as inside the window.
 *
 * <p>The window's size (imageHeight) is not changed: mods such as Inventory Profiles Next place
 * their buttons from it, and they belong above the player's main rows, which stay where they are.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements BackpackScreen {
	@Shadow protected int topPos;
	@Shadow protected int leftPos;
	@Shadow @Final protected int imageHeight;
	@Shadow @Final protected int imageWidth;
	@Shadow @Final protected AbstractContainerMenu menu;

	@Unique private BackpackPanel.Spec sotatweaks$spec;
	@Unique private boolean sotatweaks$below;
	/** Whether a backpack was worn when the layout was chosen. */
	@Unique private boolean sotatweaks$wornAtLayout;

	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Override
	public BackpackPanel.Spec sotatweaks$backpackSpec() {
		return this.sotatweaks$spec;
	}

	@Override
	public boolean sotatweaks$backpackBelow() {
		return this.sotatweaks$below;
	}

	@Override
	public boolean sotatweaks$isOnBackpack(double x, double y) {
		if (this.sotatweaks$spec == null) {
			return false;
		}
		if (this.sotatweaks$below) {
			return x >= 0 && x < this.imageWidth && y >= 0 && y < this.imageHeight + BackpackPanel.EXTRA_HEIGHT;
		}
		return BackpackPanel.isOverSide(this.width, this.leftPos, this.imageWidth, x, y, this.sotatweaks$preferLeft());
	}

	/** The enchanting table's list uses the right side, so the backpack goes left there. */
	@Override
	public boolean sotatweaks$preferLeft() {
		return (Object) this instanceof EnchantmentScreen && SotaTweaksConfig.get().enchanting.enabled;
	}

	@Unique
	private int sotatweaks$roomAbove() {
		return (Object) this instanceof InventoryScreen && EquipmentSlotsClient.usesRowAboveArmor(this.menu)
				? EquipmentSlotsClient.ROW_ROOM : 0;
	}

	/** init runs again on every resize, so this is decided again each time. */
	@Inject(method = "init", at = @At("HEAD"))
	private void sotatweaks$chooseLayout(CallbackInfo ci) {
		this.sotatweaks$spec = BackpackPanel.specFor(this);
		this.sotatweaks$wornAtLayout = BackpackPanel.shown();
		this.sotatweaks$below = this.sotatweaks$spec != null && BackpackPanel.shown()
				&& BackpackPanel.fitsBelow(this.menu, this.imageWidth, this.imageHeight, this.height, this.sotatweaks$roomAbove());
	}

	/**
	 * Putting the backpack on or taking it off while the screen is open (in its slot, from the
	 * inventory) changes the layout: the screen is laid out again, so "Below" gets its rows under
	 * the window instead of the side strip.
	 */
	@Inject(method = "tick", at = @At("HEAD"))
	private void sotatweaks$relayoutOnBackpackChange(CallbackInfo ci) {
		if ((this.sotatweaks$spec != null || (Object) this instanceof CreativeModeInventoryScreen)
				&& this.sotatweaks$wornAtLayout != BackpackPanel.shown()) {
			this.rebuildWidgets();
		}
	}

	/** Centers the taller window, keeping the equipment row above the armor on screen. */
	@Inject(method = "init", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;topPos:I", shift = At.Shift.AFTER))
	private void sotatweaks$centerTallerWindow(CallbackInfo ci) {
		// Creative: the inventory tab gets taller with the backpack; the window moves up once for
		// every tab, so its top (and the top tabs) stay put when switching tabs. 32 = room for the top tabs.
		if ((Object) this instanceof CreativeModeInventoryScreen && BackpackPanel.shown()) {
			this.topPos = Math.max(32, (this.height - this.imageHeight - BackpackPanel.EXTRA_HEIGHT) / 2);
			return;
		}
		if (this.sotatweaks$below) {
			int centered = (this.height - this.imageHeight - BackpackPanel.EXTRA_HEIGHT) / 2;
			this.topPos = Math.max(centered, this.sotatweaks$roomAbove() + 2);
		}
	}

	/** The backpack's sort button (a press straight from the mouse handler, see MouseHandlerMixin). */
	@Override
	public boolean sotatweaks$pressBackpack(double mouseX, double mouseY, int button) {
		if (this.sotatweaks$spec == null || button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !BackpackPanel.isOverSortButton(this.menu, this.sotatweaks$below,
				this.width, this.leftPos, this.topPos, this.imageWidth, mouseX, mouseY, this.sotatweaks$preferLeft())) {
			return false;
		}
		ClientPlayNetworking.send(new SortBackpackPayload());
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
		return true;
	}

	/** A click on the backpack is not "outside the window" (which would drop the carried item). */
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean sotatweaks$backpackIsInside(boolean outside, double mouseX, double mouseY, int left, int top) {
		return outside && !this.sotatweaks$isOnBackpack(mouseX - left, mouseY - top);
	}
}
