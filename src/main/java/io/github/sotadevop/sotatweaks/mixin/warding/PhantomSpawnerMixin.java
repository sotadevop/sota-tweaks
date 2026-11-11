package io.github.sotadevop.sotatweaks.mixin.warding;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.sotadevop.sotatweaks.warding.WardingStone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Warding Stone: phantoms that would appear inside a stone's box are left out. */
@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
	@WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
	private boolean sotatweaks$ward(ServerLevel level, Entity phantom) {
		return !WardingStone.isWarded(level, phantom.blockPosition());
	}
}
