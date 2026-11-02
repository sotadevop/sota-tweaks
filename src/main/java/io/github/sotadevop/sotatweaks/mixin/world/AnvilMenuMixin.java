package io.github.sotadevop.sotatweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Anvil without "Too Expensive!": the cost is capped at 39 levels whenever the anvil sets it, so
 * vanilla's check (40 or more blocks the result) never triggers. You still pay up to 39 levels.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@WrapOperation(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V"))
	private void sotatweaks$capCost(DataSlot slot, int cost, Operation<Void> original) {
		original.call(slot, SotaTweaksConfig.get().anvil.enabled ? Math.min(cost, SotaTweaksConfig.AnvilConfig.MAX_COST) : cost);
	}
}
