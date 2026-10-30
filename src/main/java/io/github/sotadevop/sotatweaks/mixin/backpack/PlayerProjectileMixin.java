package io.github.sotadevop.sotatweaks.mixin.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


/**
 * Backpack as part of the inventory: bows and crossbows use arrows (and fireworks) from the worn
 * backpack when the inventory has none. The stack handed out is the backpack's own; once vanilla has
 * taken one, the change is written into the backpack item at the end of the tick.
 */
@Mixin(Player.class)
public abstract class PlayerProjectileMixin {
	@Inject(method = "getProjectile", at = @At("RETURN"), cancellable = true)
	private void sotatweaks$ammoFromBackpack(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
		if (!cir.getReturnValue().isEmpty() || !(weapon.getItem() instanceof ProjectileWeaponItem bow)) {
			return;
		}
		Player player = (Player) (Object) this;
		ItemStack ammo = Backpack.find(player, bow.getAllSupportedProjectiles());
		if (!ammo.isEmpty()) {
			if (player instanceof ServerPlayer serverPlayer) {
				Backpack.USED_AMMO.add(serverPlayer);
			}
			cir.setReturnValue(ammo);
		}
	}
}
