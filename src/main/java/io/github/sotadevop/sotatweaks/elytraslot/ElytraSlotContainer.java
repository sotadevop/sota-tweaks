package io.github.sotadevop.sotatweaks.elytraslot;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The one-item container behind the elytra slot in the inventory screen.
 *
 * <p>On the server it reads and writes the player's attachment ({@link ElytraSlot#ITEM}), which is
 * what gets saved and synced. On the client it is a plain one-slot container that the game fills
 * through its normal menu sync, because clients never write the attachment themselves.
 */
public class ElytraSlotContainer extends SimpleContainer {
	private final Player owner;

	public ElytraSlotContainer(Player owner) {
		super(1);
		this.owner = owner;
	}

	/** The server player, or null on the client (then the plain container is used). */
	private ServerPlayer server() {
		return this.owner instanceof ServerPlayer serverPlayer ? serverPlayer : null;
	}

	@Override
	public ItemStack getItem(int slot) {
		ServerPlayer player = this.server();
		return player == null ? super.getItem(slot) : ElytraSlot.get(player);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		ServerPlayer player = this.server();
		if (player == null) {
			super.setItem(slot, stack);
		} else {
			ElytraSlot.set(player, stack);
		}
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ServerPlayer player = this.server();
		if (player == null) {
			return super.removeItem(slot, amount);
		}
		ItemStack current = ElytraSlot.get(player);
		if (current.isEmpty() || amount <= 0) {
			return ItemStack.EMPTY;
		}
		int taken = Math.min(amount, current.getCount());
		ItemStack result = current.copyWithCount(taken);
		ElytraSlot.set(player, current.copyWithCount(current.getCount() - taken));
		return result;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ServerPlayer player = this.server();
		if (player == null) {
			return super.removeItemNoUpdate(slot);
		}
		ItemStack current = ElytraSlot.get(player);
		ElytraSlot.set(player, ItemStack.EMPTY);
		return current;
	}

	@Override
	public boolean isEmpty() {
		ServerPlayer player = this.server();
		return player == null ? super.isEmpty() : ElytraSlot.get(player).isEmpty();
	}

	@Override
	public void clearContent() {
		ServerPlayer player = this.server();
		if (player == null) {
			super.clearContent();
		} else {
			ElytraSlot.set(player, ItemStack.EMPTY);
		}
	}

	/** Called by the menu after the stack was changed in place; sends the new state to the clients. */
	@Override
	public void setChanged() {
		super.setChanged();
		ServerPlayer player = this.server();
		if (player != null) {
			ElytraSlot.resync(player);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
