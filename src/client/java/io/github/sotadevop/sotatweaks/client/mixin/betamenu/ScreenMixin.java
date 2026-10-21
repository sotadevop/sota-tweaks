package io.github.sotadevop.sotatweaks.client.mixin.betamenu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.sotadevop.sotatweaks.client.betamenu.BetaBackground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Beta Menu: replaces the modern menu backgrounds for every screen that uses the vanilla background
 * code. When the tweak is off, each wrapper just calls the original.
 *
 * <p>Screens that draw their own background (some mods' settings screens) are deliberately left alone.
 * WrapMethod is used instead of a cancelling injection or an overwrite: other mods can wrap the same
 * methods, and all wrappers still run in a chain.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Shadow
	@Final
	protected Minecraft minecraft;

	@Shadow
	public int width;

	@Shadow
	public int height;

	/** The rotating panorama (title screen, and menus opened from it) becomes dirt. */
	@WrapMethod(method = "extractPanorama")
	private void sotatweaks$dirtInsteadOfPanorama(GuiGraphicsExtractor graphics, float partialTick, Operation<Void> original) {
		if (!BetaBackground.active()) {
			original.call(graphics, partialTick);
			return;
		}
		BetaBackground.dirt(graphics, 0, 0, this.width, this.height);
	}

	/** Beta had no background blur. */
	@WrapMethod(method = "extractBlurredBackground")
	private void sotatweaks$noBlur(GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (!BetaBackground.active()) {
			original.call(graphics);
		}
	}

	/** Menu background: dirt in the main menus, the dark see-through gradient while in a world. */
	@WrapMethod(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V")
	private void sotatweaks$betaMenuBackground(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
			Operation<Void> original) {
		if (!BetaBackground.active()) {
			original.call(graphics, x, y, width, height);
		} else if (this.minecraft.level == null) {
			BetaBackground.dirt(graphics, x, y, width, height);
		} else {
			BetaBackground.inGame(graphics, x, y, width, height);
		}
	}
}
