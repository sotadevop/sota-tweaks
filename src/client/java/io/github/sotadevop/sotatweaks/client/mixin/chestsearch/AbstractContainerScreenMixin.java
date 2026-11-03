package io.github.sotadevop.sotatweaks.client.mixin.chestsearch;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearch;
import io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearchField;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chest Search: adds the search field to chest-like screens, dims what doesn't match, and keeps
 * typed letters in the field (otherwise "E" would close the chest and number keys would move items).
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements ChestSearchField {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;
	@Shadow @Final protected AbstractContainerMenu menu;
	@Shadow @Final protected int imageWidth;

	@Unique
	private EditBox sotatweaks$search;
	@Unique
	private Button sotatweaks$clear;

	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Override
	public EditBox sotatweaks$searchField() {
		return this.sotatweaks$search;
	}

	@Override
	public Button sotatweaks$clearButton() {
		return this.sotatweaks$clear;
	}

	/** init runs again on every resize; the old field is gone with the cleared widgets, the text stays. */
	@Inject(method = "init", at = @At("TAIL"))
	private void sotatweaks$addSearchField(CallbackInfo ci) {
		String previous = this.sotatweaks$search != null ? this.sotatweaks$search.getValue() : null;
		this.sotatweaks$search = null;
		if (!ChestSearch.appliesTo(this)) {
			return;
		}
		this.sotatweaks$search = ChestSearch.isInventory(this)
				? ChestSearch.createInventoryField(this.font, this.menu, this.leftPos, this.topPos, this.imageWidth)
				: ChestSearch.createField(this.font, this.leftPos, this.topPos);
		if (previous != null) {
			this.sotatweaks$search.setValue(previous);
		}
		this.addRenderableWidget(this.sotatweaks$search);
		this.sotatweaks$clear = this.addRenderableWidget(ChestSearch.createClearButton(this.sotatweaks$search));
	}

	/** Keeps the inventory's field next to the window when the recipe book moves it. */
	@Inject(method = "extractContents", at = @At("HEAD"))
	private void sotatweaks$followWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (this.sotatweaks$search != null && ChestSearch.isInventory(this)) {
			ChestSearch.placeInventoryField(this.sotatweaks$search, this.sotatweaks$clear, this.menu, this.leftPos, this.topPos, this.imageWidth);
		}
	}

	@Inject(method = "extractContents", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlots(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V",
			shift = At.Shift.AFTER))
	private void sotatweaks$dimNonMatching(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (this.sotatweaks$search != null && ChestSearch.appliesTo(this)) {
			ChestSearch.dimNonMatching(graphics, this.menu, this.sotatweaks$search, ChestSearch.isInventory(this));
		}
	}

	/** While the field is focused, every key except Escape goes to it. */
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$typeInSearch(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		EditBox field = this.sotatweaks$search;
		if (field != null && field.isFocused() && event.key() != InputConstants.KEY_ESCAPE) {
			field.keyPressed(event);
			cir.setReturnValue(true);
		}
	}

	/** Clicking anywhere else (a slot, for example) takes the focus away from the field. */
	@Inject(method = "mouseClicked", at = @At("HEAD"))
	private void sotatweaks$unfocusSearch(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		EditBox field = this.sotatweaks$search;
		if (field != null && field.isFocused() && !field.isMouseOver(event.x(), event.y())) {
			field.setFocused(false);
			this.setFocused(null);
		}
	}
}
