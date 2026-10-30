package io.github.sotadevop.sotatweaks.mixin.pearl;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.pearl.PermanentPearl;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Perma Pearl: teleporting with it doesn't hurt (a normal pearl still deals its 5 damage). */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {
	@WrapOperation(method = "onHit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerPlayer;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private boolean sotatweaks$noDamage(ServerPlayer player, ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
		if (((ThrownEnderpearl) (Object) this).getItem().is(PermanentPearl.ITEM)) {
			return false;
		}
		return original.call(player, level, source, amount);
	}
}
