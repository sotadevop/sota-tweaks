package io.github.sotadevop.sotatweaks.warding;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The Warding Stone block; its settings live in {@link WardingStoneBlockEntity}. */
public class WardingStoneBlock extends Block implements EntityBlock {
	public WardingStoneBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new WardingStoneBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof WardingStoneBlockEntity stone) {
			WardingStone.open(serverPlayer, pos, stone.settings());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level instanceof ServerLevel serverLevel && !oldState.is(this)) {
			// The block entity doesn't exist yet; setPlacedBy updates the size from the item.
			WardingStone.track(serverLevel, pos, WardSettings.DEFAULT);
		}
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof WardingStoneBlockEntity stone) {
			WardingStone.track(serverLevel, pos, stone.settings());
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		WardingStone.untrack(level, pos);
	}

	/**
	 * Now and then a faint rune drifts down into a camouflaged stone, so it can be found when you
	 * look for it (if particles are on in the settings).
	 */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!SotaTweaksConfig.get().wardingStone.showParticles() || random.nextInt(3) != 0
				|| !(level.getBlockEntity(pos) instanceof WardingStoneBlockEntity stone) || stone.settings().camouflage().isEmpty()) {
			return;
		}
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 1.1;
		double z = pos.getZ() + 0.5;
		// Enchant particles fly from (position + offset) to the position: they rise out of thin air above the stone and sink into it.
		level.addParticle(ParticleTypes.ENCHANT, x, y, z, random.nextFloat() - 0.5, random.nextFloat() * 0.6 + 0.4, random.nextFloat() - 0.5);
	}
}
