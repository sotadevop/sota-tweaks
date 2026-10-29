package io.github.sotadevop.sotatweaks.backpack;

import net.minecraft.world.entity.player.Player;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * One of the backpack's slots in the inventory menu (and in chest-like menus).
 *
 * <p>{@code @IPNPlayerSideOnly} tells Inventory Profiles Next that these slots belong to the
 * player, not to an open chest: sorting a chest leaves them alone, and "move to container" style
 * actions don't treat them as part of the chest. Without that mod the annotation does nothing. Only active while a backpack is worn. The
 * inventory screen places it in the panel under the window.
 */
@IPNPlayerSideOnly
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
