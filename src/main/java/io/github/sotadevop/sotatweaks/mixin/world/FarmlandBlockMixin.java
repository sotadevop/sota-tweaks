package io.github.sotadevop.sotatweaks.mixin.world;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No crop trampling: landing on farmland no longer turns it into dirt. Fall damage stays. */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
	@WrapWithCondition(method = "fallOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToBaseBlock(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
	private boolean sotatweaks$noTrampling(FarmlandBlock block, Entity entity, BlockState state, Level level, BlockPos pos) {
		return !SotaTweaksConfig.get().noTrampling.enabled;
	}
}
