package io.github.sotadevop.sotatweaks.client.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Inventory Profiles Next: its profile bar sits right under the window, measured from the window's
 * original bottom. With the backpack rows below, that bottom is in the middle of the rows, so the
 * bar is moved down by the rows' height and sits under the whole window again.
 *
 * <p>Only applied when IPN is installed (the mixin config is optional and the target pseudo).
 */
@Pseudo
@Mixin(targets = "org.anti_ad.mc.ipnext.gui.inject.ProfilesUICollectionWidget", remap = false)
public abstract class IpnProfileBarMixin {
	@ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "Lorg/anti_ad/mc/common/math2d/Rectangle;getBottom()I"))
	private int sotatweaks$belowBackpack(int bottom) {
		if (Minecraft.getInstance().gui.screen() instanceof BackpackScreen screen && screen.sotatweaks$backpackBelow()) {
			return bottom + BackpackPanel.EXTRA_HEIGHT;
		}
		return bottom;
	}
}
