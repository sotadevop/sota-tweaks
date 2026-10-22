package io.github.sotadevop.sotatweaks.equipment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Equipment Slots: gliding with the elytra slot. */
public final class Elytra {
	private Elytra() {
	}

	/** Whether the player can glide with the item in the elytra slot. Same rule as vanilla's chest slot. */
	public static boolean canGlideWith(Player player) {
		ItemStack stack = ExtraSlot.ELYTRA.getIfEnabled(player);
		return ExtraSlot.ELYTRA.fits(stack) && !stack.nextDamageWillBreak();
	}

	/** One point of wear while gliding, like vanilla does for the chest slot every second. */
	public static void wear(ServerPlayer player) {
		ItemStack stack = ExtraSlot.ELYTRA.get(player);
		if (stack.isEmpty()) {
			return;
		}
		stack.hurtAndBreak(1, player.level(), player, item -> {
		});
		ExtraSlot.ELYTRA.resync(player);
	}
}
