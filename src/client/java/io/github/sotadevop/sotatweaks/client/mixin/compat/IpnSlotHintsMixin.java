package io.github.sotadevop.sotatweaks.client.mixin.compat;

import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import org.anti_ad.mc.ipnext.integration.SlotIntegrationData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Inventory Profiles Next: its sorting and moving treat every slot that isn't the player's own
 * inventory as part of the open container, so sorting a chest also filled the backpack. IPN has a
 * per slot class "ignore" hint (normally from its config files); the backpack slots get it here,
 * so IPN leaves them alone everywhere. The backpack has its own sort button instead.
 *
 * <p>Only applied when IPN is installed (the mixin config is optional and the target pseudo).
 */
@Pseudo
@Mixin(targets = "org.anti_ad.mc.ipnext.integration.SlotIntegrationHints", remap = false)
public abstract class IpnSlotHintsMixin {
	private static final String BACKPACK_SLOT = BackpackSlot.class.getName();

	@Inject(method = "hintFor", at = @At("HEAD"), cancellable = true, require = 0)
	private void sotatweaks$ignoreBackpack(String slotClass, CallbackInfoReturnable<SlotIntegrationData> cir) {
		if (BACKPACK_SLOT.equals(slotClass)) {
			cir.setReturnValue(new SlotIntegrationData(true));
		}
	}
}
