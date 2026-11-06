package io.github.sotadevop.sotatweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Anvil without "Too Expensive!": the cost is capped at 39 levels whenever the anvil sets it, so
 * vanilla's check (40 or more blocks the result) never triggers. You still pay up to 39 levels.
 * The repair cost also stops rising: the result keeps the higher repair cost of its two inputs
 * instead of vanilla's doubled one, so the price of using the anvil again stays the same.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@WrapOperation(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V"))
	private void sotatweaks$capCost(DataSlot slot, int cost, Operation<Void> original) {
		original.call(slot, SotaTweaksConfig.get().anvil.enabled ? Math.min(cost, SotaTweaksConfig.AnvilConfig.MAX_COST) : cost);
	}

	@Inject(method = "createResult", at = @At("TAIL"))
	private void sotatweaks$keepRepairCost(CallbackInfo ci) {
		if (!SotaTweaksConfig.get().anvil.enabled) {
			return;
		}
		net.minecraft.world.inventory.AbstractContainerMenu menu = (net.minecraft.world.inventory.AbstractContainerMenu) (Object) this;
		net.minecraft.world.item.ItemStack result = menu.getSlot(2).getItem();
		if (result.isEmpty()) {
			return;
		}
		int left = menu.getSlot(0).getItem().getOrDefault(net.minecraft.core.component.DataComponents.REPAIR_COST, 0);
		int right = menu.getSlot(1).getItem().getOrDefault(net.minecraft.core.component.DataComponents.REPAIR_COST, 0);
		result.set(net.minecraft.core.component.DataComponents.REPAIR_COST, Math.max(left, right));
	}
}
