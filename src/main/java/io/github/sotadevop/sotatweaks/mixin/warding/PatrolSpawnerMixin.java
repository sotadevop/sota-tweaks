package io.github.sotadevop.sotatweaks.mixin.warding;

import io.github.sotadevop.sotatweaks.warding.WardingStone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Warding Stone: no pillager patrol members inside a stone's box. */
@Mixin(PatrolSpawner.class)
public abstract class PatrolSpawnerMixin {
	@Inject(method = "spawnPatrolMember", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$ward(ServerLevel level, BlockPos pos, RandomSource random, boolean leader, CallbackInfoReturnable<Boolean> cir) {
		if (WardingStone.isWarded(level, pos)) {
			cir.setReturnValue(false);
		}
	}
}
