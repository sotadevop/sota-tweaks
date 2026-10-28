package io.github.sotadevop.sotatweaks.equipment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The one-item container behind an extra slot in the inventory screen.
 *
 * <p>On the server it reads and writes the player's attachment for that slot, which is what gets
 * saved and synced. On the client it is a plain one-slot container that the game fills through
 * its normal menu sync, because clients never write the attachments themselves.
 */
public class ExtraSlotContainer extends SimpleContainer {
	private final Player owner;
	private final ExtraSlot slot;

	public ExtraSlotContainer(Player owner, ExtraSlot slot) {
		super(1);
		this.owner = owner;
		this.slot = slot;
	}

	public ExtraSlot slot() {
		return this.slot;
	}

	/** The server player, or null on the client (then the plain container is used). */
	private ServerPlayer server() {
		return this.owner instanceof ServerPlayer serverPlayer ? serverPlayer : null;
	}

	@Override
	public ItemStack getItem(int index) {
		ServerPlayer player = this.server();
		return player == null ? super.getItem(index) : this.slot.get(player);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		ServerPlayer player = this.server();
		if (player == null) {
			super.setItem(index, stack);
		} else {
			this.slot.set(player, stack);
		}
	}

	@Override
	public ItemStack removeItem(int index, int amount) {
		ServerPlayer player = this.server();
		if (player == null) {
			return super.removeItem(index, amount);
		}
		ItemStack current = this.slot.get(player);
		if (current.isEmpty() || amount <= 0) {
			return ItemStack.EMPTY;
		}
		int taken = Math.min(amount, current.getCount());
		if (taken == current.getCount()) {
			this.slot.set(player, ItemStack.EMPTY);
			return current;
		}
		ItemStack result = current.copyWithCount(taken);
		this.slot.set(player, current.copyWithCount(current.getCount() - taken));
		return result;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		ServerPlayer player = this.server();
		if (player == null) {
			return super.removeItemNoUpdate(index);
		}
		ItemStack current = this.slot.get(player);
		this.slot.set(player, ItemStack.EMPTY);
		return current;
	}

	@Override
	public boolean isEmpty() {
		ServerPlayer player = this.server();
		return player == null ? super.isEmpty() : this.slot.get(player).isEmpty();
	}

	@Override
	public void clearContent() {
		ServerPlayer player = this.server();
		if (player == null) {
			super.clearContent();
		} else {
			this.slot.set(player, ItemStack.EMPTY);
		}
	}

	/** Called by the menu after the stack was changed in place; sends the new state to the clients. */
	@Override
	public void setChanged() {
		super.setChanged();
		ServerPlayer player = this.server();
		if (player != null) {
			this.slot.resync(player);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
