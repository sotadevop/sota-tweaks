package io.github.sotadevop.sotatweaks.mixin.backpack;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackContainer;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.mixin.equipment.AbstractContainerMenuInvoker;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Backpack: its 27 slots in every other screen that shows the player's inventory (crafting table,
 * furnaces, anvil, smithing table, enchanting table, grindstone, stonecutter, loom, cartography
 * table, brewing stand, hopper, dispenser, crafter, beacon, villager, horse). Chests and shulker
 * boxes have their own mixin (ContainerMenusMixin) with chest-specific shift-click rules.
 *
 * <p>The slots go after all vanilla slots, on both sides, so slot numbers match; they are only
 * active while a backpack is worn. Shift-click from the backpack moves into the inventory. For
 * every other shift-click the backpack slots are taken out of the slot list while vanilla's own
 * logic runs (some menus move "up to the end of the list"), so vanilla behaves exactly as without
 * the backpack.
 */
@Mixin({CraftingMenu.class, AbstractFurnaceMenu.class, ItemCombinerMenu.class, GrindstoneMenu.class, StonecutterMenu.class,
		LoomMenu.class, CartographyTableMenu.class, BrewingStandMenu.class, HopperMenu.class, DispenserMenu.class,
		CrafterMenu.class, BeaconMenu.class, MerchantMenu.class, AbstractMountInventoryMenu.class, EnchantmentMenu.class,
		// Subclasses whose own constructor adds the player's slots after the parent's has finished:
		net.minecraft.world.inventory.HorseInventoryMenu.class, net.minecraft.world.inventory.NautilusInventoryMenu.class,
		net.minecraft.world.inventory.FurnaceMenu.class, net.minecraft.world.inventory.BlastFurnaceMenu.class,
		net.minecraft.world.inventory.SmokerMenu.class, net.minecraft.world.inventory.AnvilMenu.class,
		net.minecraft.world.inventory.SmithingMenu.class})
public abstract class BackpackMenusMixin {
	@Unique
	private List<Slot> sotatweaks$detached;

	/**
	 * After any constructor: adds the slots once the player's inventory slots exist. Constructors
	 * that call another one, and a subclass constructor after its parent's (FurnaceMenu after
	 * AbstractFurnaceMenu, AnvilMenu after ItemCombinerMenu), run this more than once, so it checks
	 * the slots themselves: a field would exist once per class and let both add the rows.
	 */
	@Inject(method = "<init>*", at = @At("TAIL"), require = 0)
	private void sotatweaks$addBackpack(CallbackInfo ci) {
		AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
		if (hasBackpack(menu)) {
			return;
		}
		Player player = null;
		for (Slot slot : menu.slots) {
			if (slot.container instanceof Inventory inventory) {
				player = inventory.player;
				break;
			}
		}
		if (player == null) {
			return;
		}
		if (menu instanceof EnchantmentMenu) {
			// The enchanting table shows the worn armor and equipment slots next to the character,
			// so worn gear can be enchanted without taking it off first. Added before the backpack,
			// whose slots must stay the last ones.
			for (net.minecraft.world.entity.EquipmentSlot slot : io.github.sotadevop.sotatweaks.equipment.EnchantingEquipment.ARMOR) {
				((AbstractContainerMenuInvoker) menu).sotatweaks$addSlot(new io.github.sotadevop.sotatweaks.equipment.WornArmorSlot(player, slot));
			}
			for (io.github.sotadevop.sotatweaks.equipment.ExtraSlot type : io.github.sotadevop.sotatweaks.equipment.EnchantingEquipment.EXTRA) {
				((AbstractContainerMenuInvoker) menu).sotatweaks$addSlot(new io.github.sotadevop.sotatweaks.equipment.ExtraInventorySlot(player, type));
			}
		}
		BackpackContainer backpack = new BackpackContainer(player);
		for (int i = 0; i < Backpack.SIZE; i++) {
			((AbstractContainerMenuInvoker) menu).sotatweaks$addSlot(new BackpackSlot(player, backpack, i));
		}
	}

	/** The backpack rows are always the last slots. */
	@Unique
	private static boolean hasBackpack(AbstractContainerMenu menu) {
		return !menu.slots.isEmpty() && menu.slots.getLast() instanceof BackpackSlot;
	}

	@WrapMethod(method = "quickMoveStack", require = 0)
	private ItemStack sotatweaks$quickMove(Player player, int index, Operation<ItemStack> original) {
		AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
		if (this.sotatweaks$detached != null || !hasBackpack(menu)) {
			return original.call(player, index);
		}
		Slot clicked = index >= 0 && index < menu.slots.size() ? menu.slots.get(index) : null;
		List<Slot> detached = new ArrayList<>();
		while (!menu.slots.isEmpty() && menu.slots.getLast() instanceof BackpackSlot) {
			detached.addFirst(menu.slots.removeLast());
		}
		this.sotatweaks$detached = detached;
		try {
			if (clicked instanceof BackpackSlot) {
				asInventory(menu, player, clicked, original);
				return ItemStack.EMPTY;
			}
			ItemStack result = original.call(player, index);
			if (clicked != null && !(clicked.container instanceof Inventory) && Backpack.worn(player)) {
				overflowToBackpack(player, clicked, detached);
			}
			return result;
		} finally {
			menu.slots.addAll(detached);
			this.sotatweaks$detached = null;
		}
	}

	/**
	 * Shift-click out of a station (furnace output, brewing stand, ...): what didn't fit into the
	 * full inventory goes into the backpack, like in chests. Taken through the slot, so the furnace
	 * still gives its experience. A crafting result only moves if all of it fits, because taking
	 * part of it would still use up the whole recipe.
	 */
	@Unique
	private static void overflowToBackpack(Player player, Slot clicked, List<Slot> backpack) {
		ItemStack rest = clicked.getItem();
		if (rest.isEmpty() || !Backpack.allowed(rest) || !clicked.mayPickup(player)) {
			return;
		}
		int room = 0;
		for (Slot slot : backpack) {
			ItemStack inside = slot.getItem();
			if (inside.isEmpty() ? slot.mayPlace(rest) : ItemStack.isSameItemSameComponents(inside, rest)) {
				room += slot.getMaxStackSize(rest) - inside.getCount();
			}
		}
		int moving = Math.min(room, rest.getCount());
		if (moving <= 0 || clicked instanceof net.minecraft.world.inventory.ResultSlot && moving < rest.getCount()) {
			return;
		}
		ItemStack taken = clicked.remove(moving);
		clicked.onTake(player, taken.copy());
		for (int pass = 0; pass < 2 && !taken.isEmpty(); pass++) {
			for (Slot slot : backpack) {
				ItemStack inside = slot.getItem();
				if (pass == 0 && !inside.isEmpty() && ItemStack.isSameItemSameComponents(inside, taken)) {
					int add = Math.min(taken.getCount(), slot.getMaxStackSize(taken) - inside.getCount());
					inside.grow(add);
					taken.shrink(add);
					slot.setChanged();
				} else if (pass == 1 && inside.isEmpty() && slot.mayPlace(taken)) {
					slot.set(taken.split(Math.min(taken.getCount(), slot.getMaxStackSize(taken))));
				}
				if (taken.isEmpty()) {
					break;
				}
			}
		}
	}

	/**
	 * Shift-click from the backpack works like from the inventory: the stack is put into one of the
	 * player's main inventory slots for a moment and vanilla's own shift-click runs for that slot (so
	 * a sword goes into the enchanting table, fuel into the furnace, ...). What vanilla doesn't move
	 * goes into the inventory if there is room, the rest stays in the backpack.
	 */
	@Unique
	private static void asInventory(AbstractContainerMenu menu, Player player, Slot clicked, Operation<ItemStack> original) {
		if (!clicked.hasItem()) {
			return;
		}
		int stand = -1;
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (slot.container instanceof Inventory && slot.getContainerSlot() >= 9
					&& slot.getContainerSlot() < 36) {
				stand = i;
				break;
			}
		}
		if (stand < 0) {
			toInventory(menu, clicked);
			return;
		}
		Slot standSlot = menu.slots.get(stand);
		Inventory inventory = (Inventory) standSlot.container;
		int standIndex = standSlot.getContainerSlot();
		ItemStack kept = inventory.getItem(standIndex);
		ItemStack moving = clicked.getItem();
		int before = moving.getCount();
		inventory.setItem(standIndex, moving.copy());
		original.call(player, stand);
		ItemStack rest = inventory.getItem(standIndex);
		inventory.setItem(standIndex, kept);
		clicked.set(rest.isEmpty() ? ItemStack.EMPTY : rest);
		if (!rest.isEmpty()) {
			toInventory(menu, clicked);
		} else if (before > 0) {
			clicked.setChanged();
		}
	}

	/** Backpack -> the player's inventory (main rows first, then the hotbar). */
	@Unique
	private static ItemStack toInventory(AbstractContainerMenu menu, Slot clicked) {
		if (!clicked.hasItem()) {
			return ItemStack.EMPTY;
		}
		int start = -1;
		int end = -1;
		for (int i = 0; i < menu.slots.size(); i++) {
			if (menu.slots.get(i).container instanceof Inventory) {
				start = start < 0 ? i : start;
				end = i + 1;
			}
		}
		if (start < 0) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = clicked.getItem();
		int before = stack.getCount();
		((AbstractContainerMenuInvoker) menu).sotatweaks$moveItemStackTo(stack, start, end, false);
		if (stack.getCount() != before) {
			if (stack.isEmpty()) {
				clicked.setByPlayer(ItemStack.EMPTY);
			} else {
				clicked.setChanged();
			}
		}
		return ItemStack.EMPTY;
	}
}
