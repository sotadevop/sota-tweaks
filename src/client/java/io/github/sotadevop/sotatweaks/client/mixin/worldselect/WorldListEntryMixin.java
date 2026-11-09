package io.github.sotadevop.sotatweaks.client.mixin.worldselect;

import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelect;
import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * One world row in select mode: a checkbox at the right end (vanilla's checkbox sprites, so
 * resource packs restyle it), and clicks tick the world instead of selecting or joining it.
 * Ctrl-click or Shift-click outside select mode turns it on. Worlds that can't be deleted (locked,
 * open elsewhere) get no checkbox.
 */
@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class WorldListEntryMixin {
	private static final Identifier BOX = Identifier.withDefaultNamespace("widget/checkbox");
	private static final Identifier BOX_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/checkbox_highlighted");
	private static final Identifier TICKED = Identifier.withDefaultNamespace("widget/checkbox_selected");
	private static final Identifier TICKED_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/checkbox_selected_highlighted");
	/** Space between the checkbox and the row's right edge. */
	private static final int MARGIN = 2;
	private static final int WHITE = -1;
	private static final int BLACK = 0xFF000000;

	@Shadow @Final private WorldSelectionList list;
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private Screen screen;
	@Shadow @Final private LevelSummary summary;

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$tick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (!(this.screen instanceof MultiSelectHost host) || !MultiSelect.enabled()) {
			return;
		}
		MultiSelect state = host.sotatweaks$multiSelect();
		boolean entering = !state.active();
		if (entering && !event.hasControlDown() && !event.hasShiftDown()) {
			return;
		}
		cir.setReturnValue(true);
		if (!this.summary.canDelete()) {
			return;
		}
		LevelSummary previous = this.list.getSelected() instanceof WorldSelectionList.WorldListEntry selected
				&& selected != (Object) this ? selected.getLevelSummary() : null;
		state.click(MultiSelect.visible(this.list), this.summary, previous, event.hasShiftDown());
		if (entering) {
			this.list.setSelected((WorldSelectionList.Entry) null);
		}
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		host.sotatweaks$refresh();
	}

	/**
	 * In select mode the row draws as not hovered, so vanilla's "play" arrow over the icon doesn't
	 * show: a click ticks the world there, it doesn't join it.
	 */
	@ModifyVariable(method = "extractContent", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private boolean sotatweaks$noJoinArrow(boolean hovered) {
		return hovered && !(this.screen instanceof MultiSelectHost host && host.sotatweaks$multiSelect().active());
	}

	/**
	 * Ticked rows get the outline vanilla draws around the selected world (the same two fills as
	 * {@code AbstractSelectionList.extractSelection}, white for focus), before the row's content.
	 */
	@Inject(method = "extractContent", at = @At("HEAD"))
	private void sotatweaks$outline(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick,
			CallbackInfo ci) {
		if (this.screen instanceof MultiSelectHost host && host.sotatweaks$multiSelect().isChecked(this.summary)) {
			WorldSelectionList.Entry self = (WorldSelectionList.Entry) (Object) this;
			int left = self.getX();
			int top = self.getY();
			int right = left + self.getWidth();
			int bottom = top + self.getHeight();
			graphics.fill(left, top, right, bottom, WHITE);
			graphics.fill(left + 1, top + 1, right - 1, bottom - 1, BLACK);
		}
	}

	@Inject(method = "extractContent", at = @At("RETURN"))
	private void sotatweaks$checkbox(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick,
			CallbackInfo ci) {
		if (!(this.screen instanceof MultiSelectHost host) || !host.sotatweaks$multiSelect().active() || !this.summary.canDelete()) {
			return;
		}
		WorldSelectionList.Entry self = (WorldSelectionList.Entry) (Object) this;
		int size = Checkbox.getBoxSize(this.minecraft.font);
		int x = self.getContentRight() - size - MARGIN;
		int y = self.getContentYMiddle() - size / 2;
		boolean ticked = host.sotatweaks$multiSelect().isChecked(this.summary);
		hovered = self.isMouseOver(mouseX, mouseY);
		Identifier sprite = ticked ? (hovered ? TICKED_HIGHLIGHTED : TICKED) : (hovered ? BOX_HIGHLIGHTED : BOX);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, size, size);
	}
}
