package io.github.sotadevop.sotatweaks.mixin.equipment;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackContainer;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.equipment.ExtraInventorySlot;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Equipment Slots: adds the extra slots to the player's inventory menu, after all vanilla slots,
 * so their numbers don't change. Client and server both build this menu, so both get the slots and
 * the game's normal menu sync keeps them up to date.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {
	/** Vanilla's main inventory and hotbar slots in this menu, and the offhand. */
	private static final int INVENTORY_START = 9;
	private static final int OFFHAND = 45;
	private static final int ARMOR_START = 5;
	private static final int HOTBAR_START = 36;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void sotatweaks$addExtraSlots(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
		for (ExtraSlot type : ExtraSlot.values()) {
			((AbstractContainerMenuInvoker) this).sotatweaks$addSlot(new ExtraInventorySlot(owner, type));
		}
		// The backpack's 27 slots come last.
		BackpackContainer backpack = new BackpackContainer(owner);
		this.sotatweaks$backpackStart = ((InventoryMenu) (Object) this).slots.size();
		for (int i = 0; i < Backpack.SIZE; i++) {
			((AbstractContainerMenuInvoker) this).sotatweaks$addSlot(new BackpackSlot(owner, backpack, i));
		}
	}

	@Unique
	private int sotatweaks$backpackStart;

	/** Moves the clicked slot's stack into a range of slots; true if anything moved. */
	@Unique
	private boolean sotatweaks$move(Slot from, int start, int end) {
		ItemStack stack = from.getItem();
		int before = stack.getCount();
		((AbstractContainerMenuInvoker) this).sotatweaks$moveItemStackTo(stack, start, end, false);
		if (stack.getCount() == before) {
			return false;
		}
		if (stack.isEmpty()) {
			from.setByPlayer(ItemStack.EMPTY);
		} else {
			from.setChanged();
		}
		return true;
	}

	/**
	 * Shift-click. The backpack is part of the inventory, so it works like the main rows:
	 * <ul>
	 * <li>an item from the inventory or the backpack that fits an empty extra slot goes there first;</li>
	 * <li>backpack: like a main row slot, i.e. armor onto the body, everything else into the hotbar;</li>
	 * <li>hotbar, armor, offhand: into the main rows, and into the backpack when those are full
	 * (see {@link #sotatweaks$overflowToBackpack});</li>
	 * <li>shift-clicking an extra slot moves its item back into the inventory.</li>
	 * </ul>
	 */
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$quickMoveExtra(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		InventoryMenu menu = (InventoryMenu) (Object) this;
		Slot clicked = menu.slots.get(index);
		if (!clicked.hasItem()) {
			return;
		}
		if (clicked instanceof BackpackSlot) {
			// Run the main-row shift-click for it: put the stack into the first main slot for a
			// moment, let the normal rules move it, and put what stays back into the backpack.
			Slot stand = menu.slots.get(INVENTORY_START);
			ItemStack kept = stand.container.getItem(stand.getContainerSlot());
			stand.container.setItem(stand.getContainerSlot(), clicked.getItem().copy());
			menu.quickMoveStack(player, INVENTORY_START);
			ItemStack rest = stand.container.getItem(stand.getContainerSlot());
			stand.container.setItem(stand.getContainerSlot(), kept);
			clicked.set(rest.isEmpty() ? ItemStack.EMPTY : rest);
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (clicked instanceof ExtraInventorySlot) {
			ItemStack moving = clicked.getItem().copy();
			if (player.getInventory().add(moving) && moving.isEmpty()) {
				clicked.setByPlayer(ItemStack.EMPTY);
			}
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (index < INVENTORY_START || index > OFFHAND) {
			return;
		}
		for (Slot slot : menu.slots) {
			if (slot instanceof ExtraInventorySlot extra && !extra.hasItem() && extra.mayPlace(clicked.getItem())) {
				extra.setByPlayer(clicked.getItem().split(1));
				clicked.setChanged();
				cir.setReturnValue(ItemStack.EMPTY);
				return;
			}
		}
	}

	/** Hotbar, armor or offhand: what didn't fit into the full main rows goes into the backpack. */
	@Inject(method = "quickMoveStack", at = @At("RETURN"))
	private void sotatweaks$overflowToBackpack(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		InventoryMenu menu = (InventoryMenu) (Object) this;
		boolean hotbar = index >= HOTBAR_START && index < OFFHAND;
		boolean worn = index >= ARMOR_START && index < INVENTORY_START || index == OFFHAND;
		if ((hotbar || worn) && index < menu.slots.size() && menu.slots.get(index).hasItem() && Backpack.worn(player)) {
			this.sotatweaks$move(menu.slots.get(index), this.sotatweaks$backpackStart, this.sotatweaks$backpackStart + Backpack.SIZE);
		}
	}
}
