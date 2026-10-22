package io.github.sotadevop.sotatweaks.mixin.elytraslot;

import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Elytra Slot: on death, the slot's item drops with the rest of the inventory (unless kept). */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void sotatweaks$dropElytraSlot(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player) {
			ElytraSlot.dropOnDeath(player, level);
		}
	}
}
