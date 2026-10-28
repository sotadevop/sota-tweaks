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
	 * Shift-click: an item from the inventory that fits an empty extra slot goes there first;
	 * shift-clicking an extra slot moves its item back into the inventory. Everything else is vanilla.
	 */
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$quickMoveExtra(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		InventoryMenu menu = (InventoryMenu) (Object) this;
		Slot clicked = menu.slots.get(index);
		if (!clicked.hasItem()) {
			return;
		}
		if (clicked instanceof BackpackSlot) {
			// Backpack -> inventory (main rows first, then the hotbar).
			this.sotatweaks$move(clicked, INVENTORY_START, OFFHAND);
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
		// With a backpack worn, shift-click moves items from the inventory into it, like into an
		// open chest. If it is full, vanilla's main <-> hotbar move happens instead.
		if (index != OFFHAND && Backpack.worn(player)
				&& this.sotatweaks$move(clicked, this.sotatweaks$backpackStart, this.sotatweaks$backpackStart + Backpack.SIZE)) {
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}
}
