package io.github.sotadevop.sotatweaks.equipment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * One of the player's four armor slots, for screens that don't have them (the enchanting table).
 * Works like the inventory's armor slots: only fitting armor, one item, Curse of Binding keeps it
 * on, and putting armor on plays its sound. The position is set by the screen.
 */
public class WornArmorSlot extends Slot {
	/** The player's Inventory keeps the armor at 36 (feet) to 39 (head). */
	private static final int ARMOR_START = 36;

	private final Player owner;
	private final EquipmentSlot slot;

	public WornArmorSlot(Player owner, EquipmentSlot slot) {
		super(owner.getInventory(), ARMOR_START + slot.getIndex(), 0, -2000);
		this.owner = owner;
		this.slot = slot;
	}

	public EquipmentSlot equipmentSlot() {
		return this.slot;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return this.owner.getEquipmentSlotForItem(stack) == this.slot;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean mayPickup(Player player) {
		ItemStack stack = this.getItem();
		return stack.isEmpty() || player.isCreative()
				|| !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
	}

	@Override
	public void setByPlayer(ItemStack stack, ItemStack previous) {
		this.owner.onEquipItem(this.slot, previous, stack);
		super.setByPlayer(stack, previous);
	}

	@Override
	public Identifier getNoItemIcon() {
		return Identifier.withDefaultNamespace("container/slot/" + switch (this.slot) {
			case HEAD -> "helmet";
			case CHEST -> "chestplate";
			case LEGS -> "leggings";
			default -> "boots";
		});
	}
}
