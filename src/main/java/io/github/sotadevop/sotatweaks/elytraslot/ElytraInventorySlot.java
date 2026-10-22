package io.github.sotadevop.sotatweaks.elytraslot;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The elytra slot in the player's inventory menu. Accepts one elytra (or any other chest glider).
 * While the tweak is off it only shows up if something is still in it, so it can be taken out.
 */
public class ElytraInventorySlot extends Slot {
	/** Position in the survival inventory, right above the offhand slot. */
	public static final int X = 77;
	public static final int Y = 44;

	/** Gray elytra outline shown while the slot is empty, like the armor slots' outlines. */
	private static final Identifier EMPTY_ICON = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "container/slot/elytra");

	public ElytraInventorySlot(Player owner) {
		super(new ElytraSlotContainer(owner), 0, X, Y);
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return ElytraSlot.enabled() && ElytraSlot.fits(stack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean isActive() {
		return ElytraSlot.enabled() || this.hasItem();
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
		return EMPTY_ICON;
	}
}
