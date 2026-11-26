package io.github.sotadevop.sotatweaks.linked;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Linked Doors & Gates: after a player opens or closes a door, fence gate or trapdoor by hand, the
 * blocks linked to it follow. Shift + right-click with empty hands (vanilla's only way to use a
 * block while sneaking) moves just the clicked one. Runs on the server only; the client gets the
 * new states as normal block updates. Powered blocks are left alone, redstone decides those.
 */
public final class LinkedOpening {
	/** At most this many blocks follow one click, so a long fence line doesn't swing open. */
	public static final int MAX_LINKED = 24;
	/** A door row links at most this many doors, the clicked one included. */
	public static final int DOOR_ROW = 5;
	/** Gates link within at most 5 wide by 5 high, the clicked one included. */
	public static final int GATE_WIDTH = 5;
	public static final int GATE_HEIGHT = 5;
	/** Trapdoors: up to 8 to each side. */
	public static final int TRAPDOOR_WIDTH = 17;

	private LinkedOpening() {
	}

	private static boolean active(Level level, Player player) {
		return !level.isClientSide() && SotaTweaksConfig.get().linked.enabled && !player.isSecondaryUseActive();
	}

	/** Two gates link when they face along the same axis, so they stand in one line or on top of each other. */
	public static boolean gatesLink(BlockState a, BlockState b) {
		return b.getBlock() instanceof FenceGateBlock
				&& a.getValue(FenceGateBlock.FACING).getAxis() == b.getValue(FenceGateBlock.FACING).getAxis();
	}

	public static void afterGate(Level level, BlockPos origin, Player player) {
		if (!active(level, player) || !SotaTweaksConfig.get().linked.gates) {
			return;
		}
		BlockState clicked = level.getBlockState(origin);
		if (!(clicked.getBlock() instanceof FenceGateBlock)) {
			return;
		}
		boolean open = clicked.getValue(FenceGateBlock.OPEN);
		Direction facing = clicked.getValue(FenceGateBlock.FACING);
		Direction along = facing.getClockWise();
		Direction[] steps = {along, along.getOpposite(), Direction.UP, Direction.DOWN};
		for (BlockPos pos : flood(level, origin, steps, (from, to) -> gatesLink(clicked, to), along.getAxis(), GATE_WIDTH, GATE_HEIGHT)) {
			BlockState state = level.getBlockState(pos);
			if (state.getValue(FenceGateBlock.POWERED) || state.getValue(FenceGateBlock.OPEN) == open
					&& state.getValue(FenceGateBlock.FACING) == facing) {
				continue;
			}
			level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, open).setValue(FenceGateBlock.FACING, facing),
					Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
			level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		}
	}

	public static void afterDoor(Level level, BlockPos pos, Player player) {
		if (!active(level, player) || !SotaTweaksConfig.get().linked.doors) {
			return;
		}
		BlockState clicked = level.getBlockState(pos);
		if (!(clicked.getBlock() instanceof DoorBlock)) {
			return;
		}
		Direction facing = clicked.getValue(DoorBlock.FACING);
		boolean open = clicked.getValue(DoorBlock.OPEN);
		Direction along = facing.getClockWise();
		// Doors standing in one line with the same facing, at the same height: a double door, or a
		// wider entrance of up to 5 doors.
		Set<BlockPos> row = flood(level, pos, new Direction[] {along, along.getOpposite()}, (from, to) -> to.getBlock() instanceof DoorBlock
				&& to.getValue(DoorBlock.FACING) == facing && to.getValue(DoorBlock.HALF) == clicked.getValue(DoorBlock.HALF),
				along.getAxis(), DOOR_ROW, 1);
		for (BlockPos otherPos : row) {
			BlockState other = level.getBlockState(otherPos);
			if (other.getBlock() instanceof DoorBlock door && door.type().canOpenByHand() && !other.getValue(DoorBlock.POWERED)
					&& other.getValue(DoorBlock.OPEN) != open) {
				door.setOpen(player, level, other, otherPos, open);
			}
		}
	}

	public static void afterTrapdoor(Level level, BlockPos origin, Player player) {
		if (!active(level, player) || !SotaTweaksConfig.get().linked.trapdoors) {
			return;
		}
		BlockState clicked = level.getBlockState(origin);
		if (!(clicked.getBlock() instanceof TrapDoorBlock)) {
			return;
		}
		boolean open = clicked.getValue(TrapDoorBlock.OPEN);
		Direction facing = clicked.getValue(TrapDoorBlock.FACING);
		Direction along = facing.getClockWise();
		// Along the hinge line with the same facing, plus the trapdoor right in front facing back
		// (a hatch whose two halves swing apart).
		Direction[] steps = {along, along.getOpposite(), Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
		Set<BlockPos> linked = flood(level, origin, steps, (from, to) -> {
			if (!(to.getBlock() instanceof TrapDoorBlock) || to.getValue(TrapDoorBlock.HALF) != clicked.getValue(TrapDoorBlock.HALF)) {
				return false;
			}
			return to.getValue(TrapDoorBlock.FACING).getAxis() == facing.getAxis();
		}, along.getAxis(), TRAPDOOR_WIDTH, 1);
		for (BlockPos pos : linked) {
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof TrapDoorBlock trapdoor) || !((TrapDoorBlockAccess) trapdoor).sotatweaks$canOpenByHand()
					|| state.getValue(TrapDoorBlock.POWERED) || state.getValue(TrapDoorBlock.OPEN) == open) {
				continue;
			}
			level.setBlock(pos, state.setValue(TrapDoorBlock.OPEN, open), Block.UPDATE_CLIENTS);
			if (state.getValue(TrapDoorBlock.WATERLOGGED)) {
				level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
			}
			level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		}
	}

	private interface Link {
		boolean test(BlockState from, BlockState to);
	}

	/**
	 * Blocks reachable from origin in the given steps where each step passes the link test, nearest
	 * first, as long as the group stays within width blocks along the row and height blocks up. A
	 * trapdoor step forward/back must also turn the facing around (a hatch), a sideways step must
	 * keep it. The origin itself is not included.
	 */
	private static Set<BlockPos> flood(Level level, BlockPos origin, Direction[] steps, Link link, Direction.Axis rowAxis,
			int width, int height) {
		Set<BlockPos> seen = new HashSet<>();
		seen.add(origin);
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		int[] span = {origin.get(rowAxis), origin.get(rowAxis), origin.getY(), origin.getY()};
		while (!queue.isEmpty() && seen.size() <= MAX_LINKED) {
			BlockPos from = queue.poll();
			BlockState fromState = level.getBlockState(from);
			for (Direction step : steps) {
				BlockPos to = from.relative(step);
				int r = to.get(rowAxis);
				int y = to.getY();
				if (seen.contains(to) || Math.max(span[1], r) - Math.min(span[0], r) >= width
						|| Math.max(span[3], y) - Math.min(span[2], y) >= height) {
					continue;
				}
				BlockState toState = level.getBlockState(to);
				if (!link.test(fromState, toState) || !trapdoorStepOk(fromState, toState, step, rowAxis)) {
					continue;
				}
				span[0] = Math.min(span[0], r);
				span[1] = Math.max(span[1], r);
				span[2] = Math.min(span[2], y);
				span[3] = Math.max(span[3], y);
				seen.add(to);
				queue.add(to);
				if (seen.size() > MAX_LINKED) {
					break;
				}
			}
		}
		seen.remove(origin);
		return seen;
	}

	private static boolean trapdoorStepOk(BlockState from, BlockState to, Direction step, Direction.Axis rowAxis) {
		if (!(from.getBlock() instanceof TrapDoorBlock)) {
			return true;
		}
		Direction fromFacing = from.getValue(TrapDoorBlock.FACING);
		Direction toFacing = to.getValue(TrapDoorBlock.FACING);
		if (step.getAxis() == rowAxis) {
			return toFacing == fromFacing;
		}
		// Forward: the free edge points at the other trapdoor, whose free edge points back.
		return step == fromFacing && toFacing == fromFacing.getOpposite();
	}
}
