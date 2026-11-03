package io.github.sotadevop.sotatweaks.client.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.client.compat.IpnBackpackArea;
import org.anti_ad.mc.ipnext.inventory.AreaType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Inventory Profiles Next: the backpack counts as part of the player's own inventory. IPN sorts,
 * moves and takes items by "areas" of slots: the player's storage rows, the hotbar, the open
 * container, ... Without this, IPN would take the backpack slots (which don't belong to the
 * player's Inventory object) for part of the open container.
 *
 * <ul>
 * <li>player storage = the main rows plus the backpack: "move matching / all to the chest" also
 * empties the backpack, taking from the chest fills it when the inventory is full, and sorting the
 * inventory sorts the backpack with it;</li>
 * <li>the container areas leave the backpack out: sorting a chest only sorts the chest.</li>
 * </ul>
 *
 * <p>Only applied when IPN is installed (the mixin config is optional and the target pseudo).
 */
@Pseudo
@Mixin(targets = "org.anti_ad.mc.ipnext.inventory.AreaTypes", remap = false)
public abstract class IpnAreaTypesMixin {
	@Unique
	private static final AreaType BACKPACK = IpnBackpackArea.INSTANCE;

	@ModifyReturnValue(method = "getPlayerStorage", at = @At("RETURN"), require = 0)
	private AreaType sotatweaks$storageWithBackpack(AreaType storage) {
		return storage.plus(BACKPACK);
	}

	@ModifyReturnValue(method = "getItemStorage", at = @At("RETURN"), require = 0)
	private AreaType sotatweaks$containerWithoutBackpack(AreaType container) {
		return container.minus(BACKPACK);
	}

	@ModifyReturnValue(method = "getSortableItemStorage", at = @At("RETURN"), require = 0)
	private AreaType sotatweaks$sortableWithoutBackpack(AreaType container) {
		return container.minus(BACKPACK);
	}
}
