package io.github.sotadevop.sotatweaks.backpack;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The backpack: one item, worn in its own equipment slot. While worn, its 27 slots appear as a panel
 * under the inventory (see BackpackSlot), and picked-up items go into it when the inventory is full.
 *
 * <p>The contents are always stored in the backpack item itself (the vanilla "container" component,
 * like a shulker box). So taking it off keeps everything inside, and it drops on death as one item
 * with its contents. There is one source of truth, so nothing can be duplicated or lost by moving
 * the backpack around.
 */
public final class Backpack {
	public static final int ROWS = 3;
	public static final int SIZE = ROWS * 9;

	public static final ResourceKey<Item> KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "backpack"));

	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY,
			new Item(new Item.Properties()
					.setId(KEY)
					.stacksTo(1)
					.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)));

	private Backpack() {
	}

	/** Called once at start-up; touching the class runs the registration above. */
	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.accept(ITEM));
	}

	/** Whether the player wears a backpack and the tweak is on. Works on both sides. */
	public static boolean worn(Player player) {
		return !ExtraSlot.BACKPACK.getIfEnabled(player).isEmpty();
	}

	/**
	 * Whether an item may go into a backpack. No nesting: no other backpack and no shulker box (or
	 * anything else that carries its own container contents), so storage can't be stacked endlessly.
	 */
	public static boolean allowed(ItemStack stack) {
		if (stack.is(ITEM) || stack.is(ItemTags.SHULKER_BOXES)) {
			return false;
		}
		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		return contents == null || contents.equals(ItemContainerContents.EMPTY);
	}

	/**
	 * A stack in the worn backpack matching the test (the live stack: changing it changes the
	 * backpack; call {@link #changed} afterwards), or EMPTY. Lets the backpack count as part of the
	 * inventory wherever items are looked for.
	 */
	public static ItemStack find(Player player, java.util.function.Predicate<ItemStack> test) {
		BackpackContainer container = worn(player) ? container(player) : null;
		if (container == null) {
			return ItemStack.EMPTY;
		}
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (!stack.isEmpty() && test.test(stack)) {
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/** Players whose bow took ammo from the backpack this tick (written at the end of the tick). */
	public static final java.util.Set<ServerPlayer> USED_AMMO = new java.util.HashSet<>();

	/** Writes changes made to stacks from {@link #find} into the worn backpack. */
	public static void changed(Player player) {
		BackpackContainer container = container(player);
		if (container != null) {
			container.setChanged();
		}
	}

	/** Whether the inventory or the worn backpack holds a matching item. */
	public static boolean carries(Player player, java.util.function.Predicate<ItemStack> test) {
		return player.getInventory().contains(test) || !find(player, test).isEmpty();
	}

	/** The backpack container of a player's inventory menu, or null. */
	public static BackpackContainer container(Player player) {
		for (Slot slot : player.inventoryMenu.slots) {
			if (slot.container instanceof BackpackContainer container) {
				return container;
			}
		}
		return null;
	}

	/**
	 * Puts as much of the stack as fits into the worn backpack (server only): first onto matching
	 * stacks, then into empty slots. The stack is shrunk by what went in.
	 */
	public static void insert(ServerPlayer player, ItemStack stack) {
		if (!SotaTweaksConfig.get().backpack.autoPickup || !worn(player) || !allowed(stack)) {
			return;
		}
		BackpackContainer container = container(player);
		if (container == null) {
			return;
		}
		ItemStack rest = container.addItem(stack.copy());
		stack.setCount(rest.getCount());
	}
}
