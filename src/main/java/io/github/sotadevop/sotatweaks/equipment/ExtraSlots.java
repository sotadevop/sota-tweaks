package io.github.sotadevop.sotatweaks.equipment;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Locale;

/** Equipment Slots: what applies to all extra slots at once. */
public final class ExtraSlots {
	/**
	 * What the light slot accepts (sotatweaks:light_slot): torches and lanterns. A tag, so data
	 * packs can add to it. Kept here, as enum constants can't use static fields of their own enum.
	 */
	public static final TagKey<Item> LIGHT_SLOT_ITEMS = TagKey.create(Registries.ITEM,
			Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "light_slot"));

	private ExtraSlots() {
	}

	/** Called once at start-up; touching the enum registers the attachments. */
	public static void register() {
		ExtraSlot.values();
	}

	/**
	 * The switched-on, empty slot an item would go into on right-click, or null. Works on both
	 * sides: clients see the slots through the synced attachments.
	 */
	public static ExtraSlot freeSlotFor(Player player, ItemStack stack) {
		for (ExtraSlot slot : ExtraSlot.values()) {
			if (slot.available(player) && slot.fits(stack) && slot.get(player).isEmpty()) {
				return slot;
			}
		}
		return null;
	}

	/**
	 * Unlocks every slot the player has an item for: anywhere in the inventory or the worn backpack, worn, or held. Runs
	 * on the server twice a second. A slot stays unlocked once unlocked, also after death.
	 */
	public static void checkUnlocks(ServerPlayer player) {
		for (ExtraSlot slot : ExtraSlot.values()) {
			if (Boolean.TRUE.equals(player.getAttached(slot.unlocked)) || !slot.enabled()) {
				continue;
			}
			boolean found = !slot.get(player).isEmpty() || player.getInventory().contains(slot::fits)
					|| !io.github.sotadevop.sotatweaks.backpack.Backpack.find(player, slot::fits).isEmpty();
			for (EquipmentSlot worn : EquipmentSlot.values()) {
				found |= slot.fits(player.getItemBySlot(worn));
			}
			if (found) {
				slot.unlock(player);
				player.sendOverlayMessage(Component.translatable("sotatweaks.equipmentslots.unlocked",
						Component.translatable("sotatweaks.equipmentslots." + slot.name().toLowerCase(Locale.ROOT))));
			}
		}
	}

	/**
	 * Drops the slots' items when the player dies, unless items are kept (the keep_inventory game
	 * rule or the Keep Inventory tweak). Curse of Vanishing destroys an item instead, like in the
	 * normal inventory.
	 */
	public static void dropOnDeath(ServerPlayer player, ServerLevel level) {
		boolean keep = level.getGameRules().get(GameRules.KEEP_INVENTORY) || SotaTweaksConfig.get().keepInventory.enabled;
		if (keep) {
			return;
		}
		for (ExtraSlot slot : ExtraSlot.values()) {
			ItemStack stack = slot.get(player);
			if (stack.isEmpty()) {
				continue;
			}
			slot.set(player, ItemStack.EMPTY);
			if (!EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
				player.spawnAtLocation(level, stack);
			}
		}
	}
}
