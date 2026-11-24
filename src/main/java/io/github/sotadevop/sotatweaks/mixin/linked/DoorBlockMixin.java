package io.github.sotadevop.sotatweaks.mixin.linked;

import io.github.sotadevop.sotatweaks.linked.LinkedOpening;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** After a wooden door is opened or closed by hand, the other half of a double door follows. */
@Mixin(DoorBlock.class)
public abstract class DoorBlockMixin {
	@Inject(method = "useWithoutItem", at = @At("RETURN"))
	private void sotatweaks$linked(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction()) {
			LinkedOpening.afterDoor(level, pos, player);
		}
	}
}
