package io.github.sotadevop.sotatweaks.client.mixin.gamemode;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.client.gamemode.GameModeKey;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Game Mode Key counts like vanilla's F4 inside the switcher (select the next mode), so the
 * switcher, its icons and its cycling stay vanilla's own.
 */
@Mixin(GameModeSwitcherScreen.class)
public abstract class GameModeSwitcherScreenMixin implements GameModeKey.SwitcherAccess {
	@Shadow
	private void switchToHoveredGameMode() {
		throw new AssertionError();
	}

	@WrapOperation(method = "keyPressed", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/KeyMapping;matches(Lnet/minecraft/client/input/KeyEvent;)Z"))
	private boolean sotatweaks$ourKeyCycles(KeyMapping mapping, KeyEvent event, Operation<Boolean> original) {
		if (original.call(mapping, event)) {
			return true;
		}
		return GameModeKey.KEY.matches(event) && GameModeKey.pressedInSwitcher((GameModeSwitcherScreen) (Object) this);
	}

	@Override
	public void sotatweaks$switchToHovered() {
		this.switchToHoveredGameMode();
	}
}
