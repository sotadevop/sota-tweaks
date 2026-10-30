package io.github.sotadevop.sotatweaks.backpack;

import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The backpack's sort button: merges partial stacks and orders the contents by item (registry
 * order, like the creative inventory groups them), then by name, larger stacks first. Inventory
 * Profiles Next leaves the backpack alone, so this is how it gets sorted.
 */
public final class BackpackSort {
	private BackpackSort() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SortBackpackPayload.TYPE, SortBackpackPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SortBackpackPayload.TYPE, (payload, context) -> sort(context.player()));
		// Arrows taken from the backpack by bows: write the change into the backpack item.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			var used = Backpack.USED_AMMO;
			used.forEach(Backpack::changed);
			used.clear();
		});
	}

	public static void sort(ServerPlayer player) {
		ItemStack worn = ExtraSlot.BACKPACK.get(player);
		if (worn.isEmpty() || !player.containerMenu.getCarried().isEmpty()) {
			return;
		}
		NonNullList<ItemStack> items = NonNullList.withSize(Backpack.SIZE, ItemStack.EMPTY);
		worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		List<ItemStack> merged = new ArrayList<>();
		for (ItemStack stack : items) {
			ItemStack rest = stack.copy();
			for (ItemStack into : merged) {
				if (rest.isEmpty()) {
					break;
				}
				if (ItemStack.isSameItemSameComponents(into, rest) && into.getCount() < into.getMaxStackSize()) {
					int moved = Math.min(rest.getCount(), into.getMaxStackSize() - into.getCount());
					into.grow(moved);
					rest.shrink(moved);
				}
			}
			if (!rest.isEmpty()) {
				merged.add(rest);
			}
		}
		merged.sort(Comparator.<ItemStack>comparingInt(stack -> BuiltInRegistries.ITEM.getId(stack.getItem()))
				.thenComparing(stack -> stack.getHoverName().getString())
				.thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
		ItemStack sorted = worn.copy();
		sorted.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(merged));
		player.setAttached(ExtraSlot.BACKPACK.attachment, sorted);
		player.containerMenu.broadcastChanges();
	}
}
