package io.github.sotadevop.sotatweaks.mixin.durability;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * No Durability: stops items from wearing out.
 *
 * <p>Every kind of wear in 26.3 (tools, weapons, armor, elytra, shields, tridents, fishing rods,
 * carrot on a stick, ...) goes through {@code ItemStack.processDurabilityChange}: all
 * {@code hurtAndBreak} overloads and {@code hurtWithoutBreaking} call it and skip the damage when
 * it returns 0. Repairs (anvil, grindstone, Mending, crafting grid) set the damage directly and are
 * not affected.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	/**
	 * Turns any positive damage into 0. Negative values (repairs) pass through unchanged.
	 * ModifyReturnValue instead of a cancelling inject, so other mods hooking this method still run.
	 */
	@ModifyReturnValue(method = "processDurabilityChange", at = @At("RETURN"))
	private int sotatweaks$noWear(int damage) {
		return SotaTweaksConfig.get().noDurability.blocksWear() ? Math.min(damage, 0) : damage;
	}
}
