package io.github.sotadevop.sotatweaks.test;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Linked Doors & Gates in a real server world: rows follow a click, shift + empty hand moves one. */
public class LinkedTest {
	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 4; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
			}
		}
	}

	private static Player player(GameTestHelper helper, boolean sneaking) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setShiftKeyDown(sneaking);
		return player;
	}

	private static boolean open(GameTestHelper helper, BlockPos pos) {
		BlockState state = helper.getBlockState(pos);
		if (state.getBlock() instanceof DoorBlock) {
			return state.getValue(DoorBlock.OPEN);
		}
		if (state.getBlock() instanceof TrapDoorBlock) {
			return state.getValue(TrapDoorBlock.OPEN);
		}
		return state.getValue(FenceGateBlock.OPEN);
	}

	@GameTest
	public void gateRowAndStackOpenTogether(GameTestHelper helper) {
		SotaTweaksConfig.get().linked.enabled = true;
		floor(helper);
		BlockState gate = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH);
		for (int x = 0; x < 3; x++) {
			helper.setBlock(new BlockPos(x, 1, 1), gate);
		}
		helper.setBlock(new BlockPos(1, 2, 1), gate);
		helper.setBlock(new BlockPos(3, 1, 1), gate.setValue(FenceGateBlock.FACING, Direction.EAST));

		helper.useBlock(new BlockPos(1, 1, 1), player(helper, false));
		for (BlockPos pos : new BlockPos[] {new BlockPos(0, 1, 1), new BlockPos(1, 1, 1), new BlockPos(2, 1, 1), new BlockPos(1, 2, 1)}) {
			helper.assertTrue(open(helper, pos), "gate " + pos + " should be open");
		}
		helper.assertTrue(!open(helper, new BlockPos(3, 1, 1)), "a gate on the other axis must not link");

		helper.useBlock(new BlockPos(0, 1, 1), player(helper, true));
		helper.assertTrue(!open(helper, new BlockPos(0, 1, 1)), "sneaking closes the clicked gate");
		helper.assertTrue(open(helper, new BlockPos(2, 1, 1)), "sneaking leaves the others open");
		helper.succeed();
	}

	@GameTest
	public void doubleDoorOpensTogether(GameTestHelper helper) {
		SotaTweaksConfig.get().linked.enabled = true;
		floor(helper);
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		BlockState left = door.setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
		BlockState right = door.setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT);
		helper.setBlock(new BlockPos(1, 1, 1), left);
		helper.setBlock(new BlockPos(1, 2, 1), left.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		helper.setBlock(new BlockPos(2, 1, 1), right);
		helper.setBlock(new BlockPos(2, 2, 1), right.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

		helper.useBlock(new BlockPos(1, 2, 1), player(helper, false));
		helper.assertTrue(open(helper, new BlockPos(1, 1, 1)) && open(helper, new BlockPos(2, 1, 1)), "both doors open");

		helper.useBlock(new BlockPos(2, 1, 1), player(helper, true));
		helper.assertTrue(!open(helper, new BlockPos(2, 1, 1)) && open(helper, new BlockPos(1, 1, 1)), "sneaking moves one door");
		helper.succeed();
	}

	@GameTest
	public void trapdoorRowOpensTogether(GameTestHelper helper) {
		SotaTweaksConfig.get().linked.enabled = true;
		floor(helper);
		BlockState trapdoor = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.NORTH);
		for (int x = 0; x < 3; x++) {
			helper.setBlock(new BlockPos(x, 1, 2), trapdoor);
			// The hatch's other half: in front (north), facing back.
			helper.setBlock(new BlockPos(x, 1, 1), trapdoor.setValue(TrapDoorBlock.FACING, Direction.SOUTH));
		}
		helper.useBlock(new BlockPos(0, 1, 2), player(helper, false));
		for (int x = 0; x < 3; x++) {
			helper.assertTrue(open(helper, new BlockPos(x, 1, 2)), "row trapdoor " + x + " open");
			helper.assertTrue(open(helper, new BlockPos(x, 1, 1)), "hatch trapdoor " + x + " open");
		}
		helper.succeed();
	}

	@GameTest
	public void doorRowStopsAtFive(GameTestHelper helper) {
		SotaTweaksConfig.get().linked.enabled = true;
		floor(helper);
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		for (int x = 0; x < 6; x++) {
			BlockState state = door.setValue(DoorBlock.HINGE, x % 2 == 0 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
			helper.setBlock(new BlockPos(x, 1, 1), state);
			helper.setBlock(new BlockPos(x, 2, 1), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		}
		helper.useBlock(new BlockPos(0, 1, 1), player(helper, false));
		for (int x = 0; x < 5; x++) {
			helper.assertTrue(open(helper, new BlockPos(x, 1, 1)), "door " + x + " open");
		}
		helper.assertTrue(!open(helper, new BlockPos(5, 1, 1)), "the 6th door stays closed");
		helper.succeed();
	}

	@GameTest
	public void gateRowStopsAtFiveWide(GameTestHelper helper) {
		SotaTweaksConfig.get().linked.enabled = true;
		floor(helper);
		BlockState gate = Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH);
		for (int x = 0; x < 7; x++) {
			helper.setBlock(new BlockPos(x, 1, 2), gate);
		}
		helper.useBlock(new BlockPos(0, 1, 2), player(helper, false));
		for (int x = 0; x < 5; x++) {
			helper.assertTrue(open(helper, new BlockPos(x, 1, 2)), "gate " + x + " open");
		}
		helper.assertTrue(!open(helper, new BlockPos(5, 1, 2)), "the 6th gate stays closed");
		helper.succeed();
	}
}
