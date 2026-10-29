package io.github.sotadevop.sotatweaks.backpack;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * One of the backpack's slots, added to the inventory menu and to every menu that shows the
 * player's inventory. Only active while a backpack is worn; the screens place it. Inventory
 * Profiles Next is told to leave these slots alone (client mixin IpnSlotHintsMixin).
 */
public class BackpackSlot extends Slot {
	private final Player owner;

	public BackpackSlot(Player owner, BackpackContainer container, int index) {
		super(container, index, -2000, -2000);
		this.owner = owner;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return Backpack.worn(this.owner) && Backpack.allowed(stack);
	}

	@Override
	public boolean isActive() {
		return Backpack.worn(this.owner);
	}
}
