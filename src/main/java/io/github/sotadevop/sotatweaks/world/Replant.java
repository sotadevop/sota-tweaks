package io.github.sotadevop.sotatweaks.world;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Saplings that lie on the ground plant themselves, like a tree dropping its seeds. Saplings a
 * player dropped (Q, or thrown out of the inventory) are left alone, so handing them to someone
 * still works. A sapling never plants right next to another one, so a felled tree doesn't turn
 * into a thicket.
 */
public final class Replant {
	/** Checked once a second, not every tick. */
	private static final int CHECK_INTERVAL = 20;

	private Replant() {
	}

	public static void tick(ItemEntity entity) {
		SotaTweaksConfig.Replant config = SotaTweaksConfig.get().replant;
		if (!config.enabled || !(entity.level() instanceof ServerLevel level) || entity.isRemoved()
				|| entity.getAge() < config.delayTicks() || entity.getAge() % CHECK_INTERVAL != 0 || !entity.onGround()) {
			return;
		}
		ItemStack stack = entity.getItem();
		if (!stack.is(ItemTags.SAPLINGS) || !(stack.getItem() instanceof BlockItem item) || entity.getOwner() instanceof Player) {
			return;
		}
		BlockPos pos = entity.blockPosition();
		BlockState sapling = item.getBlock().defaultBlockState();
		if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()
				|| !sapling.canSurvive(level, pos) || saplingNearby(level, pos)) {
			return;
		}
		level.setBlock(pos, sapling, Block.UPDATE_ALL);
		SoundType sound = sapling.getSoundType();
		level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8f);
		stack.shrink(1);
		if (stack.isEmpty()) {
			entity.discard();
		} else {
			entity.setItem(stack);
		}
	}

	/** Whether a sapling grows in the 3 x 3 around the spot (same height). */
	private static boolean saplingNearby(ServerLevel level, BlockPos pos) {
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
			if (level.getBlockState(near).is(BlockTags.SAPLINGS)) {
				return true;
			}
		}
		return false;
	}
}
