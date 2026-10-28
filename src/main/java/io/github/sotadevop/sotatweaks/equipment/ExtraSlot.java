package io.github.sotadevop.sotatweaks.equipment;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.backpack.Backpack;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Equipment Slots: the extra slots for things worn only for their effect, so the armor slots stay
 * free for armor. Declared in body order, which is also the order they are shown in.
 *
 * <p>Each slot's item is stored on the player as a Fabric data attachment:
 * <ul>
 * <li>persistent: saved with the player, like the rest of the inventory;</li>
 * <li>synced to every client that can see the player (they draw the wings and the headgear);</li>
 * <li>copied to the new player object on respawn. Whether it survives death is decided in
 * {@link ExtraSlots#dropOnDeath}, which empties the slots first when items are dropped.</li>
 * </ul>
 * The server is the only side that writes them; clients only read them.
 */
public enum ExtraSlot {
	/** Turtle shell, carved pumpkin, mob heads: worn on the head for their effect, not as armor. */
	HEADGEAR("headgear_slot", ExtraSlot::isHeadgear),
	/** An elytra (or any chest glider), so it can be worn together with a chestplate. */
	ELYTRA("elytra_slot", ExtraSlot::isChestGlider),
	/** The backpack: its 27 slots show as a panel under the inventory while it is worn. */
	BACKPACK("backpack_slot", stack -> stack.is(Backpack.ITEM)),
	/** A totem of undying (anything with death protection), used before one held in a hand. */
	TOTEM("totem_slot", stack -> stack.has(DataComponents.DEATH_PROTECTION)),
	/**
	 * One torch or lantern, carried at the hip (item tag sotatweaks:light_slot). It glows when
	 * LambDynamicLights is installed. The Torch Key never takes it.
	 */
	LIGHT("light_slot", stack -> stack.is(ExtraSlots.LIGHT_SLOT_ITEMS));

	public final AttachmentType<ItemStack> attachment;
	/**
	 * Whether the player has unlocked this slot, by having an item for it once. Saved with the
	 * player, kept on death, and synced only to that player (their inventory screen needs it).
	 */
	public final AttachmentType<Boolean> unlocked;
	/** Gray outline shown while the slot is empty, like the armor slots' outlines. */
	public final Identifier emptyIcon;
	private final Predicate<ItemStack> fits;

	ExtraSlot(String id, Predicate<ItemStack> fits) {
		this.attachment = AttachmentRegistry.<ItemStack>builder()
				.persistent(ItemStack.OPTIONAL_CODEC)
				.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.all())
				.copyOnDeath()
				.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, id));
		this.unlocked = AttachmentRegistry.<Boolean>builder()
				.persistent(Codec.BOOL)
				.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly())
				.copyOnDeath()
				.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, id + "_unlocked"));
		this.emptyIcon = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "container/slot/" + name().toLowerCase(Locale.ROOT));
		this.fits = fits;
	}

	/** Whether the slot is switched on (the main switch and its own). */
	public boolean enabled() {
		if (this == BACKPACK) {
			// The backpack is its own tweak, with its own switch.
			return SotaTweaksConfig.get().backpack.enabled;
		}
		SotaTweaksConfig.EquipmentSlots config = SotaTweaksConfig.get().equipmentSlots;
		if (!config.enabled) {
			return false;
		}
		return switch (this) {
			case HEADGEAR -> config.headgear;
			case ELYTRA -> config.elytra;
			case TOTEM -> config.totem;
			case LIGHT -> config.light;
			case BACKPACK -> true;
		};
	}

	/**
	 * Whether the slot is shown and usable for this player: switched on and unlocked. A slot that
	 * still holds something always shows, so the item can be taken out.
	 */
	public boolean available(Player player) {
		return this.enabled() && this.isUnlocked(player);
	}

	public boolean isUnlocked(Player player) {
		return Boolean.TRUE.equals(player.getAttached(this.unlocked)) || !this.get(player).isEmpty();
	}

	/** Unlocks the slot (server only). */
	public void unlock(ServerPlayer player) {
		player.setAttached(this.unlocked, true);
	}

	/** Whether the item belongs in this slot. */
	public boolean fits(ItemStack stack) {
		return !stack.isEmpty() && this.fits.test(stack);
	}

	/** What is in this slot for the player, or an empty stack. Works on both sides. */
	public ItemStack get(Player player) {
		ItemStack stack = player.getAttached(this.attachment);
		return stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
	}

	/** What is in this slot, but only while the slot is switched on; else EMPTY. For effects. */
	public ItemStack getIfEnabled(Player player) {
		return this.enabled() ? this.get(player) : ItemStack.EMPTY;
	}

	/** Puts a stack into the slot (server only). An empty stack clears it. */
	public void set(ServerPlayer player, ItemStack stack) {
		player.setAttached(this.attachment, stack.isEmpty() ? null : stack);
	}

	/**
	 * Sends the slot to the clients again after its stack was changed in place (damage, count).
	 * Fabric syncs on setAttached, so this sets a copy.
	 */
	public void resync(ServerPlayer player) {
		ItemStack stack = this.get(player);
		player.setAttached(this.attachment, stack.isEmpty() ? null : stack.copy());
	}

	/**
	 * Head items worn for their effect, not their armor: the turtle shell (water breathing), the
	 * carved pumpkin (Endermen ignore your gaze) and mob heads (that mob spots you later).
	 */
	private static boolean isHeadgear(ItemStack stack) {
		return stack.is(Items.TURTLE_HELMET) || stack.is(Items.CARVED_PUMPKIN) || stack.is(ItemTags.SKULLS);
	}

	/** Anything that glides and is worn on the chest, like the elytra. */
	private static boolean isChestGlider(ItemStack stack) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return stack.has(DataComponents.GLIDER) && equippable != null && equippable.slot() == EquipmentSlot.CHEST;
	}
}
