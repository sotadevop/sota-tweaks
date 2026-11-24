package io.github.sotadevop.sotatweaks.mixin.linked;

import io.github.sotadevop.sotatweaks.linked.LinkedOpening;
import io.github.sotadevop.sotatweaks.linked.TrapDoorBlockAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** After a trapdoor is opened or closed by hand, the trapdoors in its row (and a facing hatch half) follow. */
@Mixin(TrapDoorBlock.class)
public abstract class TrapDoorBlockMixin implements TrapDoorBlockAccess {
	@Shadow
	@Final
	private BlockSetType type;

	@Override
	public boolean sotatweaks$canOpenByHand() {
		return this.type.canOpenByHand();
	}

	@Inject(method = "useWithoutItem", at = @At("RETURN"))
	private void sotatweaks$linked(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction()) {
			LinkedOpening.afterTrapdoor(level, pos, player);
		}
	}
}
