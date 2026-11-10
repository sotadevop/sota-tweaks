package io.github.sotadevop.sotatweaks.client.mixin.worldselect;

import io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Esc in select mode leaves select mode instead of closing the world list; Delete opens the delete confirmation. */
@Mixin(Screen.class)
public abstract class ScreenEscapeMixin {
	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$leaveSelectMode(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (event.isEscape() && this instanceof MultiSelectHost host && host.sotatweaks$multiSelect().active()) {
			host.sotatweaks$multiSelect().setActive(false);
			host.sotatweaks$refresh();
			cir.setReturnValue(true);
			return;
		}
		if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_DELETE && this instanceof MultiSelectHost host
				&& host.sotatweaks$deleteKey(event)) {
			cir.setReturnValue(true);
		}
	}
}
