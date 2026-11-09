package io.github.sotadevop.sotatweaks.client.mixin.worldselect;

import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ticked worlds get the same white outline vanilla draws around the selected world, through
 * vanilla's own outline method, so resource packs and list mods that change it change this too.
 */
@Mixin(AbstractSelectionList.class)
public abstract class WorldListOutlineMixin<E extends AbstractSelectionList.Entry<E>> {
	/** Vanilla's outline color for the focused selection. */
	private static final int WHITE = -1;

	@Shadow
	protected abstract void extractSelection(GuiGraphicsExtractor graphics, E entry, int color);

	@Shadow
	public abstract E getSelected();

	@Inject(method = "extractItem", at = @At("HEAD"))
	private void sotatweaks$outlineTicked(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, E entry,
			CallbackInfo ci) {
		if ((Object) this instanceof WorldSelectionList list
				&& entry != this.getSelected()
				&& entry instanceof WorldSelectionList.WorldListEntry world
				&& list.getScreen() instanceof MultiSelectHost host
				&& host.sotatweaks$multiSelect().isChecked(world.getLevelSummary())) {
			this.extractSelection(graphics, entry, WHITE);
		}
	}
}
