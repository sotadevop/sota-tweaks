package io.github.sotadevop.sotatweaks.client.mixin.betamenu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.client.betamenu.BetaBackground;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beta Menu: title screen details. The buttons are not touched: vanilla already uses Beta's spacing,
 * and leaving them alone keeps buttons that other mods add (Mod Menu's Mods button) working.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
	/** Beta drew the version text in this dark gray. */
	private static final int BETA_VERSION_COLOR = 0x505050;

	@Shadow
	private boolean fading;

	/** Beta showed the menu immediately; the modern menu fades in over two seconds. */
	@Inject(method = "init", at = @At("HEAD"))
	private void sotatweaks$noFadeIn(CallbackInfo ci) {
		if (BetaBackground.active()) {
			this.fading = false;
		}
	}

	/**
	 * The version line moves from the bottom left to Beta's spot in the top left, in gray. The text
	 * itself stays the real version, so it still shows that the game is modded. Only position and
	 * color change, so another mod that edits the text still works.
	 */
	@WrapOperation(
			method = "extractRenderState",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"
			)
	)
	private void sotatweaks$betaVersionText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color,
			Operation<Void> original) {
		if (!BetaBackground.active()) {
			original.call(graphics, font, text, x, y, color);
			return;
		}
		int alpha = color & 0xFF000000;
		original.call(graphics, font, text, 2, 2, alpha | BETA_VERSION_COLOR);
	}
}
