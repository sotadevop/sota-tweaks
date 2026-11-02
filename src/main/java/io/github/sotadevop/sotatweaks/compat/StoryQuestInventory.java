package io.github.sotadevop.sotatweaks.compat;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackContainer;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Tells StoryQuest what a player carries outside the normal inventory: the extra equipment slots
 * (backpack, elytra, totem, light, headgear) and everything inside the worn backpack. Then item
 * quests and StoryQuest's "Not in your inventory" count them.
 *
 * <p>Registered as the "storyquest:inventory" entrypoint in fabric.mod.json. StoryQuest only asks
 * for a plain Function, so this needs nothing from StoryQuest and is simply never called when
 * StoryQuest isn't installed. Read-only: the stacks are only looked at.
 */
public final class StoryQuestInventory implements Function<Player, List<ItemStack>> {

	@Override
	public List<ItemStack> apply(Player player) {
		List<ItemStack> out = new ArrayList<>();
		for (ExtraSlot slot : ExtraSlot.values()) {
			ItemStack stack = slot.getIfEnabled(player);
			if (!stack.isEmpty()) {
				out.add(stack);
			}
		}
		BackpackContainer backpack = Backpack.worn(player) ? Backpack.container(player) : null;
		if (backpack != null) {
			for (int i = 0; i < backpack.getContainerSize(); i++) {
				ItemStack stack = backpack.getItem(i);
				if (!stack.isEmpty()) {
					out.add(stack);
				}
			}
		}
		return out;
	}
}
