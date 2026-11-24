package io.github.sotadevop.sotatweaks.client.linked;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.linked.LinkedOpening;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/**
 * Model of a closed fence gate that stands next to another closed, linked gate: the post on that
 * side is left out and the rails are stretched to the block edge, so the rails of both gates meet
 * and the row looks like one long gate. Works on whatever model the resource pack gives the gate:
 * quads that lie within the outer 2 pixels count as post, quads that start at 2 pixels as rails.
 * A model built differently simply keeps its posts. Open gates are drawn as in vanilla.
 */
public class SeamlessGateModel extends WrapperBlockStateModel {
	private static final float POST = 2f / 16f;
	private static final float EPS = 1e-4f;

	public SeamlessGateModel(BlockStateModel wrapped) {
		super(wrapped);
	}

	private static boolean joins(BlockAndTintGetter level, BlockState state, BlockPos neighbour) {
		BlockState other = level.getBlockState(neighbour);
		return LinkedOpening.gatesLink(state, other) && !other.getValue(FenceGateBlock.OPEN)
				&& other.getValue(FenceGateBlock.IN_WALL) == state.getValue(FenceGateBlock.IN_WALL);
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
			Predicate<Direction> cullTest) {
		SotaTweaksConfig.LinkedConfig config = SotaTweaksConfig.get().linked;
		if (!config.enabled || !config.gates || !config.seamless) {
			super.emitQuads(emitter, level, pos, state, random, cullTest);
			return;
		}
		Direction.Axis row = state.getValue(FenceGateBlock.FACING).getClockWise().getAxis();
		Direction negative = Direction.fromAxisAndDirection(row, Direction.AxisDirection.NEGATIVE);
		boolean joinMin = joins(level, state, pos.relative(negative));
		boolean joinMax = joins(level, state, pos.relative(negative.getOpposite()));
		if (!joinMin && !joinMax) {
			super.emitQuads(emitter, level, pos, state, random, cullTest);
			return;
		}
		int axis = row == Direction.Axis.X ? 0 : 2;
		emitter.pushTransform(quad -> reshape(quad, axis, joinMin, joinMax));
		super.emitQuads(emitter, level, pos, state, random, cullTest);
		emitter.popTransform();
	}

	/** Drops post quads on the joined sides and stretches rails that start at the post. */
	private static boolean reshape(MutableQuadView quad, int axis, boolean joinMin, boolean joinMax) {
		float lo = Float.MAX_VALUE;
		float hi = -Float.MAX_VALUE;
		float[] c = new float[4];
		for (int i = 0; i < 4; i++) {
			c[i] = quad.posByIndex(i, axis);
			lo = Math.min(lo, c[i]);
			hi = Math.max(hi, c[i]);
		}
		if (joinMin && hi <= POST + EPS || joinMax && lo >= 1 - POST - EPS) {
			return false;
		}
		float[] target = c.clone();
		boolean changed = false;
		for (int i = 0; i < 4; i++) {
			if (joinMin && Math.abs(c[i] - POST) < EPS) {
				target[i] = 0;
				changed = true;
			} else if (joinMax && Math.abs(c[i] - (1 - POST)) < EPS) {
				target[i] = 1;
				changed = true;
			}
		}
		if (!changed) {
			return true;
		}
		float[] u = new float[4];
		float[] v = new float[4];
		float[] x = new float[4];
		float[] y = new float[4];
		float[] z = new float[4];
		for (int i = 0; i < 4; i++) {
			u[i] = quad.u(i);
			v[i] = quad.v(i);
			x[i] = quad.x(i);
			y[i] = quad.y(i);
			z[i] = quad.z(i);
		}
		for (int i = 0; i < 4; i++) {
			if (target[i] == c[i]) {
				continue;
			}
			// The neighbouring corner at the other end of the rail; the texture continues in its direction.
			int k = Math.abs(c[(i + 1) % 4] - c[i]) > EPS ? (i + 1) % 4 : (i + 3) % 4;
			float span = c[k] - c[i];
			if (Math.abs(span) < EPS) {
				return true;
			}
			float t = (c[k] - target[i]) / span;
			float nu = u[k] + (u[i] - u[k]) * t;
			float nv = v[k] + (v[i] - v[k]) * t;
			quad.pos(i, axis == 0 ? target[i] : x[i], y[i], axis == 2 ? target[i] : z[i]);
			quad.uv(i, nu, nv);
		}
		return true;
	}

	/** The look depends on the neighbours, so it can't be shared between positions. */
	@Override
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		return null;
	}
}
