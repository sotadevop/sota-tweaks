package io.github.sotadevop.sotatweaks.mixin.warding;

import io.github.sotadevop.sotatweaks.warding.WardingStone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Warding Stone: portals inside a stone's box don't spawn zombified piglins (their only random-tick job). */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$ward(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (WardingStone.isWarded(level, pos)) {
			ci.cancel();
		}
	}
}
