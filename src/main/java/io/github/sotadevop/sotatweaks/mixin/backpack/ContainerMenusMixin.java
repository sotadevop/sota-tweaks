package io.github.sotadevop.sotatweaks.mixin.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackContainer;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.mixin.equipment.AbstractContainerMenuInvoker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Backpack: the backpack's 27 slots also in chests, barrels, the ender chest and shulker boxes, after
 * all vanilla slots. They are always added (on both sides, so the slot numbers match) and only
 * active while a backpack is worn.
 *
 * <p>Shift-click: chest -> inventory first, then the backpack; backpack -> chest first, then the
 * inventory; inventory -> chest stays vanilla. (Vanilla would otherwise fill the backpack before
 * the inventory, because it moves into "everything after the chest", backwards.)
 */
@Mixin({ChestMenu.class, ShulkerBoxMenu.class})
public abstract class ContainerMenusMixin {
	private static final int PLAYER_SLOTS = 36;

	/** The container's own slot count; -1 until the backpack slots were added. */
	@Unique
	private int sotatweaks$containerSize = -1;

	/** Adds the slots once the menu's own slots exist; works for both menus' constructors. */
	@Unique
	private void sotatweaks$addBackpack(Player player) {
		AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
		if (this.sotatweaks$containerSize >= 0) {
			return;
		}
		this.sotatweaks$containerSize = menu.slots.size() - PLAYER_SLOTS;
		BackpackContainer backpack = new BackpackContainer(player);
		for (int i = 0; i < Backpack.SIZE; i++) {
			((AbstractContainerMenuInvoker) menu).sotatweaks$addSlot(new BackpackSlot(player, backpack, i));
		}
	}

	@Inject(method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;I)V",
			at = @At("TAIL"), require = 0)
	private void sotatweaks$chestBackpack(net.minecraft.world.inventory.MenuType<?> type, int id,
			net.minecraft.world.entity.player.Inventory inventory, net.minecraft.world.Container container, int rows,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.sotatweaks$addBackpack(inventory.player);
	}

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;)V",
			at = @At("TAIL"), require = 0)
	private void sotatweaks$shulkerBackpack(int id, net.minecraft.world.entity.player.Inventory inventory,
			net.minecraft.world.Container container, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		this.sotatweaks$addBackpack(inventory.player);
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$quickMoveWithBackpack(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		int size = this.sotatweaks$containerSize;
		if (size < 0) {
			return;
		}
		AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
		Slot clicked = menu.slots.get(index);
		if (!clicked.hasItem()) {
			return;
		}
		int inventoryEnd = size + PLAYER_SLOTS;
		AbstractContainerMenuInvoker invoker = (AbstractContainerMenuInvoker) menu;
		ItemStack stack = clicked.getItem();
		int before = stack.getCount();
		if (clicked instanceof BackpackSlot) {
			invoker.sotatweaks$moveItemStackTo(stack, 0, size, false);
			if (!stack.isEmpty()) {
				invoker.sotatweaks$moveItemStackTo(stack, size, inventoryEnd, true);
			}
		} else if (index < size) {
			invoker.sotatweaks$moveItemStackTo(stack, size, inventoryEnd, true);
			if (!stack.isEmpty() && Backpack.worn(player)) {
				invoker.sotatweaks$moveItemStackTo(stack, inventoryEnd, inventoryEnd + Backpack.SIZE, false);
			}
		} else {
			return; // Inventory -> chest: vanilla.
		}
		if (stack.getCount() != before) {
			if (stack.isEmpty()) {
				clicked.setByPlayer(ItemStack.EMPTY);
			} else {
				clicked.setChanged();
			}
		}
		cir.setReturnValue(ItemStack.EMPTY);
	}
}
