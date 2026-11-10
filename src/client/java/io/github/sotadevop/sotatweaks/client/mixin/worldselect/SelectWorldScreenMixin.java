package io.github.sotadevop.sotatweaks.client.mixin.worldselect;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelect;
import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost;
import io.github.sotadevop.sotatweaks.client.worldselect.WorldDeletion;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Multi-select in the world list. A vanilla "Select" button next to the search field turns select
 * mode on (it then reads "Cancel"). In select mode Play, Edit and Re-Create are greyed out, and the
 * Delete button is swapped for "Delete (n)" at the same place, which asks once for all ticked worlds
 * and deletes them through vanilla's own delete call. Vanilla's buttons are never replaced or
 * re-created, only hidden or greyed out, so other mods' changes to them stay.
 */
@Mixin(SelectWorldScreen.class)
public abstract class SelectWorldScreenMixin extends Screen implements MultiSelectHost {
	private static final int SELECT_WIDTH = 60;

	@Shadow private Button deleteButton;
	@Shadow private Button playWorldButton;
	@Shadow private Button editButton;
	@Shadow private Button recreateButton;
	@Shadow private WorldSelectionList list;

	@Unique private final MultiSelect sotatweaks$state = new MultiSelect();
	@Unique private Button sotatweaks$selectButton;
	@Unique private Button sotatweaks$deleteSelected;

	protected SelectWorldScreenMixin(Component title) {
		super(title);
	}

	@Override
	public MultiSelect sotatweaks$multiSelect() {
		return this.sotatweaks$state;
	}

	/** The header row holds the search field; the Select button goes right of it. */
	@Inject(method = "init", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/worldselection/SelectWorldScreen;createFooterButtons(Ljava/util/function/Consumer;Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList;)V"))
	private void sotatweaks$addSelectButton(CallbackInfo ci, @Local(ordinal = 1) LinearLayout searchRow) {
		this.sotatweaks$selectButton = null;
		this.sotatweaks$deleteSelected = null;
		if (!MultiSelect.enabled()) {
			this.sotatweaks$state.setActive(false);
			return;
		}
		this.sotatweaks$selectButton = searchRow.addChild(Button.builder(Component.empty(), button -> this.sotatweaks$toggle())
				.width(SELECT_WIDTH)
				.build());
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void sotatweaks$addDeleteSelected(CallbackInfo ci) {
		if (this.sotatweaks$selectButton == null || this.deleteButton == null) {
			return;
		}
		this.sotatweaks$deleteSelected = this.addRenderableWidget(Button.builder(Component.empty(), button -> this.sotatweaks$confirmDelete())
				.width(this.deleteButton.getWidth())
				.build());
		if (this.sotatweaks$state.active()) {
			this.list.setSelected((WorldSelectionList.Entry) null);
		}
		this.sotatweaks$refresh();
	}

	@Inject(method = "repositionElements", at = @At("TAIL"))
	private void sotatweaks$reposition(CallbackInfo ci) {
		this.sotatweaks$refresh();
	}

	/** Vanilla enables its buttons for the selected world; in select mode only Delete (n) is used. */
	@Inject(method = "updateButtonStatus", at = @At("RETURN"))
	private void sotatweaks$greyOut(LevelSummary summary, CallbackInfo ci) {
		this.sotatweaks$refresh();
	}

	@Unique
	private void sotatweaks$toggle() {
		this.sotatweaks$state.setActive(!this.sotatweaks$state.active());
		// No single selection in select mode; its outline would look like a tick.
		this.list.setSelected((WorldSelectionList.Entry) null);
		this.sotatweaks$refresh();
	}

	@Override
	public void sotatweaks$refresh() {
		Button select = this.sotatweaks$selectButton;
		Button delete = this.sotatweaks$deleteSelected;
		if (select == null || delete == null || this.deleteButton == null) {
			return;
		}
		boolean active = this.sotatweaks$state.active();
		select.setMessage(active ? CommonComponents.GUI_CANCEL : Component.translatable("sotatweaks.worldselect.select"));
		int count = this.sotatweaks$state.targets(MultiSelect.visible(this.list)).size();
		delete.setMessage(Component.translatable("sotatweaks.worldselect.delete", count));
		delete.setPosition(this.deleteButton.getX(), this.deleteButton.getY());
		delete.setWidth(this.deleteButton.getWidth());
		delete.visible = active;
		delete.active = count > 0;
		this.deleteButton.visible = !active;
		if (active) {
			for (Button button : new Button[] {this.playWorldButton, this.editButton, this.recreateButton}) {
				if (button != null) {
					button.active = false;
				}
			}
		}
	}

	@Override
	public boolean sotatweaks$deleteKey(net.minecraft.client.input.KeyEvent event) {
		// Delete edits text in the search field, so it only acts on the list when the field isn't focused.
		if (this.getFocused() instanceof net.minecraft.client.gui.components.EditBox) {
			return false;
		}
		if (this.sotatweaks$state.active()) {
			Button delete = this.sotatweaks$deleteSelected;
			if (delete == null || !delete.active) {
				return false;
			}
			this.sotatweaks$confirmDelete();
			return true;
		}
		if (this.deleteButton == null || !this.deleteButton.visible || !this.deleteButton.active) {
			return false;
		}
		this.deleteButton.onPress(event);
		return true;
	}

	@Unique
	private void sotatweaks$confirmDelete() {
		List<LevelSummary> targets = this.sotatweaks$state.targets(MultiSelect.visible(this.list));
		if (targets.isEmpty()) {
			return;
		}
		this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
			if (confirmed) {
				WorldDeletion.delete(this.minecraft, targets);
				this.sotatweaks$state.setActive(false);
			}
			this.minecraft.gui.setScreen(this);
			if (confirmed) {
				this.list.reloadWorldList();
			}
		}, Component.translatable("sotatweaks.worldselect.question", targets.size()), WorldDeletion.message(targets),
				Component.translatable("selectWorld.deleteButton"), CommonComponents.GUI_CANCEL));
	}
}
