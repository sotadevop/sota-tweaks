package io.github.sotadevop.sotatweaks.backpack;

import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The 27 slots of the worn backpack, as part of the player's inventory menu.
 *
 * <p>On the server, the slots are a working copy of the backpack item's contents: loaded when a
 * different backpack is worn, and written back into the item after every change (which also sends
 * it to the clients). The working copy keeps the same stack objects between changes, as menus
 * expect. On the client this is a plain container that the normal menu sync fills.
 */
public class BackpackContainer extends SimpleContainer {
	private final Player owner;
	/** The worn backpack the working copy belongs to (server only). */
	private ItemStack source = ItemStack.EMPTY;

	public BackpackContainer(Player owner) {
		super(Backpack.SIZE);
		this.owner = owner;
	}

	private ServerPlayer server() {
		return this.owner instanceof ServerPlayer serverPlayer ? serverPlayer : null;
	}

	/** Reloads the working copy if a different backpack is worn now (or none). */
	private void refresh(ServerPlayer player) {
		ItemStack worn = ExtraSlot.BACKPACK.get(player);
		if (worn == this.source) {
			return;
		}
		this.source = worn;
		NonNullList<ItemStack> items = this.getItems();
		for (int i = 0; i < items.size(); i++) {
			items.set(i, ItemStack.EMPTY);
		}
		if (!worn.isEmpty()) {
			worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		}
	}

	@Override
	public ItemStack getItem(int index) {
		ServerPlayer player = this.server();
		if (player != null) {
			this.refresh(player);
		}
		return super.getItem(index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		ServerPlayer player = this.server();
		if (player != null) {
			this.refresh(player);
			if (this.source.isEmpty()) {
				return; // No backpack worn: the slots can't take anything (mayPlace prevents it too).
			}
		}
		super.setItem(index, stack);
	}

	@Override
	public ItemStack removeItem(int index, int amount) {
		ServerPlayer player = this.server();
		if (player != null) {
			this.refresh(player);
		}
		return super.removeItem(index, amount);
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		ServerPlayer player = this.server();
		if (player != null) {
			this.refresh(player);
		}
		ItemStack removed = super.removeItemNoUpdate(index);
		this.setChanged();
		return removed;
	}

	@Override
	public ItemStack addItem(ItemStack stack) {
		ServerPlayer player = this.server();
		if (player != null) {
			this.refresh(player);
			if (this.source.isEmpty()) {
				return stack;
			}
		}
		return super.addItem(stack);
	}

	/** Writes the working copy into the worn backpack and sends it to the clients. */
	@Override
	public void setChanged() {
		super.setChanged();
		ServerPlayer player = this.server();
		if (player == null || this.source.isEmpty()) {
			return;
		}
		ItemStack updated = this.source.copy();
		updated.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.getItems()));
		player.setAttached(ExtraSlot.BACKPACK.attachment, updated);
		this.source = updated;
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}
}
