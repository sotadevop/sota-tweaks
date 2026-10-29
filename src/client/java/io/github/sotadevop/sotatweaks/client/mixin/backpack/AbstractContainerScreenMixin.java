package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backpack: lets the window grow by the backpack section before vanilla centers it, so everything
 * that depends on the window size (centering, clicks outside, other mods' buttons under the
 * window) treats the backpack rows as part of the window.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements BackpackScreen {
	/** Room the equipment slot row above the armor needs in the survival inventory. */
	private static final int ROW_ABOVE = 21;

	@Shadow protected int topPos;
	@Shadow protected int leftPos;
	@Shadow @Final @Mutable protected int imageHeight;
	@Shadow @Final protected int imageWidth;
	@Shadow @Final protected AbstractContainerMenu menu;

	@Unique private int sotatweaks$baseHeight = -1;
	@Unique private BackpackPanel.Spec sotatweaks$spec;
	@Unique private boolean sotatweaks$below;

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
	public int sotatweaks$baseHeight() {
		return this.sotatweaks$baseHeight < 0 ? this.imageHeight : this.sotatweaks$baseHeight;
	}

	@Unique
	private int sotatweaks$roomAbove() {
		return (Object) this instanceof InventoryScreen && EquipmentSlotsClient.usesRowAboveArmor(this.menu) ? ROW_ABOVE : 0;
	}

	/** init runs again on every resize, so the size is worked out from the original each time. */
	@Inject(method = "init", at = @At("HEAD"))
	private void sotatweaks$sizeForBackpack(CallbackInfo ci) {
		if (this.sotatweaks$baseHeight < 0) {
			this.sotatweaks$baseHeight = this.imageHeight;
		}
		this.imageHeight = this.sotatweaks$baseHeight;
		this.sotatweaks$spec = BackpackPanel.specFor(this);
		this.sotatweaks$below = this.sotatweaks$spec != null && BackpackPanel.shown()
				&& SotaTweaksConfig.get().backpack.position == SotaTweaksConfig.Backpack.Position.BELOW
				&& BackpackPanel.fitsBelow(this.height, this.sotatweaks$baseHeight, this.sotatweaks$roomAbove());
		if (this.sotatweaks$below) {
			this.imageHeight = this.sotatweaks$baseHeight + BackpackPanel.EXTRA_HEIGHT;
		}
	}

	/** Keeps the equipment row above the armor on screen when the taller window is centered. */
	@Inject(method = "init", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;topPos:I", shift = At.Shift.AFTER))
	private void sotatweaks$keepRowAboveVisible(CallbackInfo ci) {
		if (this.sotatweaks$below) {
			this.topPos = Math.max(this.topPos, this.sotatweaks$roomAbove() + 2);
		}
	}

	/** A click on the side strip is not "outside the window" (which would drop the carried item). */
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean sotatweaks$sideStripIsInside(boolean outside, double mouseX, double mouseY, int left, int top) {
		if (!outside || this.sotatweaks$spec == null || this.sotatweaks$below) {
			return outside;
		}
		return !BackpackPanel.isOverSide(this.width, this.leftPos, this.imageWidth, mouseX - left, mouseY - top);
	}
}
