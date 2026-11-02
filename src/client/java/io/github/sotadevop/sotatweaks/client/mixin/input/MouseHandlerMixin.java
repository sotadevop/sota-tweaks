package io.github.sotadevop.sotatweaks.client.mixin.input;

import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import io.github.sotadevop.sotatweaks.client.enchanting.EnchantListScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mod's own buttons in container screens (the enchanting list and its offer, the backpack's
 * sort button) take mouse presses here, where the game first receives them. Some mods take left
 * clicks in container screens for themselves before the screen sees them, which made these buttons
 * dead; a press on one of them is used here and goes no further. Every other press is untouched.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	private static final int PRESS = 1;

	@Shadow @Final private Minecraft minecraft;

	@Shadow
	public abstract double getScaledXPos(com.mojang.blaze3d.platform.Window window);

	@Shadow
	public abstract double getScaledYPos(com.mojang.blaze3d.platform.Window window);

	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$ownButtons(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		Screen screen = this.minecraft.gui.screen();
		if (action != PRESS || screen == null || window != this.minecraft.getWindow().handle()) {
			return;
		}
		double x = this.getScaledXPos(this.minecraft.getWindow());
		double y = this.getScaledYPos(this.minecraft.getWindow());
		int button = info.button();
		boolean used = screen instanceof EnchantListScreen list && list.sotatweaks$press(x, y, button);
		if (!used && screen instanceof BackpackScreen backpack) {
			used = backpack.sotatweaks$pressBackpack(x, y, button);
		}
		if (!used && screen instanceof io.github.sotadevop.sotatweaks.client.shulker.ShulkerOpenerScreen opener) {
			used = opener.sotatweaks$openShulker(button);
		}
		if (used) {
			ci.cancel();
		}
	}
}
