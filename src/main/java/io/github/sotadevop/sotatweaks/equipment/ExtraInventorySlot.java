package io.github.sotadevop.sotatweaks.equipment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * An extra slot in the player's inventory menu. Holds one item that fits it. It shows up once the
 * player has unlocked it (by having an item for it once) and while it is switched on; a slot that
 * still holds something always shows, so the item can be taken out.
 * The position here is a placeholder; the inventory screen places the slots when it opens.
 */
public class ExtraInventorySlot extends Slot {
	private final ExtraSlot type;
	private final Player owner;

	public ExtraInventorySlot(Player owner, ExtraSlot type) {
		super(new ExtraSlotContainer(owner, type), 0, -2000, -2000);
		this.type = type;
		this.owner = owner;
	}

	public ExtraSlot type() {
		return this.type;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return this.type.available(this.owner) && this.type.fits(stack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean isActive() {
		return this.type.available(this.owner) || this.hasItem();
	}

	/** Curse of Binding keeps it in place, like in the armor slots (except in creative). */
	@Override
	public boolean mayPickup(Player player) {
		ItemStack stack = this.getItem();
		return stack.isEmpty() || player.isCreative()
				|| !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
	}

	@Override
	public Identifier getNoItemIcon() {
		return this.type.emptyIcon;
	}
}
