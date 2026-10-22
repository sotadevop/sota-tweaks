package io.github.sotadevop.sotatweaks.mixin.elytraslot;

import io.github.sotadevop.sotatweaks.elytraslot.ElytraInventorySlot;
import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Elytra Slot: adds the slot to the player's inventory menu, after all vanilla slots, so their
 * numbers don't change. Client and server both build this menu, so both get the slot and the game's
 * normal menu sync keeps it up to date.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {
	/** Vanilla's main inventory and hotbar slots in this menu, and the offhand. */
	private static final int INVENTORY_START = 9;
	private static final int INVENTORY_END = 45;
	private static final int OFFHAND = 45;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void sotatweaks$addElytraSlot(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
		((AbstractContainerMenuInvoker) this).sotatweaks$addSlot(new ElytraInventorySlot(owner));
	}

	/**
	 * Shift-click: an elytra from the inventory goes into the empty elytra slot first; shift-clicking
	 * the elytra slot moves its item back into the inventory. Everything else is vanilla.
	 */
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$quickMoveElytra(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		InventoryMenu menu = (InventoryMenu) (Object) this;
		Slot clicked = menu.slots.get(index);
		if (!clicked.hasItem()) {
			return;
		}
		if (clicked instanceof ElytraInventorySlot) {
			ItemStack moving = clicked.getItem().copy();
			if (player.getInventory().add(moving) && moving.isEmpty()) {
				clicked.setByPlayer(ItemStack.EMPTY);
			}
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		boolean fromInventory = index >= INVENTORY_START && index <= OFFHAND;
		Slot elytraSlot = findElytraSlot(menu);
		if (fromInventory && elytraSlot != null && !elytraSlot.hasItem() && elytraSlot.mayPlace(clicked.getItem())) {
			ItemStack stack = clicked.getItem();
			elytraSlot.setByPlayer(stack.split(1));
			clicked.setChanged();
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}

	private static Slot findElytraSlot(InventoryMenu menu) {
		for (int i = menu.slots.size() - 1; i > INVENTORY_END; i--) {
			if (menu.slots.get(i) instanceof ElytraInventorySlot slot) {
				return slot;
			}
		}
		return null;
	}
}
