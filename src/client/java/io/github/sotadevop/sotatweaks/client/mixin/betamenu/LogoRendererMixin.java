package io.github.sotadevop.sotatweaks.client.mixin.betamenu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.sotadevop.sotatweaks.client.betamenu.BetaBackground;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Beta Menu: hides the "Java Edition" badge under the logo, which Beta did not have. The logo itself
 * is still drawn from textures/gui/title/minecraft.png, so a resource pack can swap in the old logo.
 */
@Mixin(LogoRenderer.class)
public abstract class LogoRendererMixin {
	/** The second blit in this method draws the edition badge; the first one is the logo. */
	@WrapOperation(
			method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IFI)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V",
					ordinal = 1
			)
	)
	private void sotatweaks$noEditionBadge(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture,
			int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color,
			Operation<Void> original) {
		if (!BetaBackground.active()) {
			original.call(graphics, pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight, color);
		}
	}
}
