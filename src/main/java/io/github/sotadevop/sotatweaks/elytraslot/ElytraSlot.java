package io.github.sotadevop.sotatweaks.elytraslot;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Elytra Slot: an extra equipment slot for an elytra, so it can be worn together with a chestplate.
 *
 * <p>The item is stored on the player as a Fabric data attachment:
 * <ul>
 * <li>persistent: saved with the player, like the rest of the inventory;</li>
 * <li>synced to every client that can see the player, so they can draw the wings;</li>
 * <li>copied to the new player object on respawn. Whether it survives death is decided in
 * {@link #dropOnDeath}, which empties it first when items are dropped.</li>
 * </ul>
 * The server is the only side that writes it; clients only read it.
 */
public final class ElytraSlot {
	public static final AttachmentType<ItemStack> ITEM = AttachmentRegistry.<ItemStack>builder()
			.persistent(ItemStack.OPTIONAL_CODEC)
			.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
			.copyOnDeath()
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "elytra_slot"));

	private ElytraSlot() {
	}

	/** Called once at start-up; touching the class registers the attachment. */
	public static void register() {
	}

	public static boolean enabled() {
		return SotaTweaksConfig.get().elytraSlot.enabled;
	}

	/** What is in the player's elytra slot, or an empty stack. Works on both sides. */
	public static ItemStack get(Player player) {
		ItemStack stack = player.getAttached(ITEM);
		return stack == null ? ItemStack.EMPTY : stack;
	}

	/** Puts a stack into the slot (server only). An empty stack clears it. */
	public static void set(ServerPlayer player, ItemStack stack) {
		player.setAttached(ITEM, stack.isEmpty() ? null : stack);
	}

	/**
	 * Sends the slot to the clients again after its stack was changed in place (damage, count).
	 * Fabric syncs on setAttached, so this sets a copy.
	 */
	public static void resync(ServerPlayer player) {
		ItemStack stack = get(player);
		player.setAttached(ITEM, stack.isEmpty() ? null : stack.copy());
	}

	/** What the slot accepts: anything that glides and is worn on the chest, like the elytra. */
	public static boolean fits(ItemStack stack) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return stack.has(DataComponents.GLIDER) && equippable != null && equippable.slot() == EquipmentSlot.CHEST;
	}

	/** Whether the player can glide with the item in the slot. Same rule as vanilla's chest slot. */
	public static boolean canGlideWith(Player player) {
		if (!enabled()) {
			return false;
		}
		ItemStack stack = get(player);
		return fits(stack) && !stack.nextDamageWillBreak();
	}

	/** One point of wear while gliding, like vanilla does for the chest slot every second. */
	public static void wear(ServerPlayer player) {
		ItemStack stack = get(player);
		if (stack.isEmpty()) {
			return;
		}
		stack.hurtAndBreak(1, player.level(), player, item -> {
		});
		resync(player);
	}

	/**
	 * Drops the slot's item when the player dies, unless items are kept (the keep_inventory game
	 * rule or the Keep Inventory tweak). Curse of Vanishing destroys it instead, like in the
	 * normal inventory.
	 */
	public static void dropOnDeath(ServerPlayer player, ServerLevel level) {
		ItemStack stack = get(player);
		if (stack.isEmpty()) {
			return;
		}
		boolean keep = level.getGameRules().get(GameRules.KEEP_INVENTORY) || SotaTweaksConfig.get().keepInventory.enabled;
		if (keep) {
			return;
		}
		set(player, ItemStack.EMPTY);
		if (!EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
			player.spawnAtLocation(level, stack);
		}
	}
}
