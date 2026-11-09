package io.github.sotadevop.sotatweaks.client.mixin.worldselect;

import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In select mode the list keeps no single selected world: clicks tick worlds instead, and a
 * selected world would get an outline that looks like a tick. Clearing (null) still works.
 */
@Mixin(WorldSelectionList.class)
public abstract class WorldListSelectionMixin {
	@Inject(method = "setSelected(Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList$Entry;)V", at = @At("HEAD"),
			cancellable = true)
	private void sotatweaks$noSelectionWhileTicking(WorldSelectionList.Entry entry, CallbackInfo ci) {
		if (entry != null && ((WorldSelectionList) (Object) this).getScreen() instanceof MultiSelectHost host
				&& host.sotatweaks$multiSelect().active()) {
			ci.cancel();
		}
	}
}
