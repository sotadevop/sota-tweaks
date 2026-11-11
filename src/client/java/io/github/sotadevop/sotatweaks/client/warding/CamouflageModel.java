package io.github.sotadevop.sotatweaks.client.warding;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.blockgetter.v2.FabricBlockGetter;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/**
 * The Warding Stone's model: its own look, or, when camouflaged, the chosen block's model (so the
 * active resource pack's textures are used) with a small engraved rune in one corner of each face.
 * The rune comes in 16 and 32 pixels and matches the camouflage texture's resolution.
 */
public class CamouflageModel extends WrapperBlockStateModel {
	private static final Identifier MARK_16 = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "block/warding_mark");
	private static final Identifier MARK_32 = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "block/warding_mark_32");
	/** How far the rune floats in front of the face, against flickering. */
	private static final float LIFT = -0.0005f;

	public CamouflageModel(BlockStateModel wrapped) {
		super(wrapped);
	}

	private static Block camouflage(BlockAndTintGetter level, BlockPos pos) {
		return ((FabricBlockGetter) level).getBlockEntityRenderData(pos) instanceof Block block ? block : null;
	}

	private static BlockStateModel modelOf(BlockState state) {
		return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
			Predicate<Direction> cullTest) {
		Block camouflage = camouflage(level, pos);
		if (camouflage == null) {
			super.emitQuads(emitter, level, pos, state, random, cullTest);
			return;
		}
		BlockState look = camouflage.defaultBlockState();
		BlockStateModel model = modelOf(look);
		model.emitQuads(emitter, level, pos, look, random, cullTest);
		if (SotaTweaksConfig.get().wardingStone.showMark()) {
			emitMark(emitter, model.particleMaterial(level, pos, look), cullTest);
		}
	}

	private static void emitMark(QuadEmitter emitter, Material.Baked camouflageTexture, Predicate<Direction> cullTest) {
		boolean fine = camouflageTexture != null && camouflageTexture.sprite().contents().width() >= 32;
		TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
		TextureAtlasSprite sprite = atlas.getSprite(fine ? MARK_32 : MARK_16);
		Material.Baked mark = new Material.Baked(sprite, false);
		for (Direction face : Direction.values()) {
			if (cullTest.test(face)) {
				continue;
			}
			emitter.square(face, 0, 0, 1, 1, LIFT);
			emitter.cullFace(face);
			emitter.materialBake(mark, MutableQuadView.BAKE_LOCK_UV);
			emitter.color(-1, -1, -1, -1);
			emitter.tintIndex(-1);
			emitter.chunkLayer(ChunkSectionLayer.CUTOUT);
			emitter.emit();
		}
	}

	/** The look depends on the block entity, so models of different stones can't be shared. */
	@Override
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		return null;
	}

	/** Breaking particles of the camouflage block. */
	@Override
	public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
		Block camouflage = camouflage(level, pos);
		if (camouflage == null) {
			return super.particleMaterial(level, pos, state);
		}
		BlockState look = camouflage.defaultBlockState();
		return modelOf(look).particleMaterial(level, pos, look);
	}

	@Override
	public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		Block camouflage = camouflage(level, pos);
		if (camouflage == null) {
			return super.materialFlags(level, pos, state, random);
		}
		BlockState look = camouflage.defaultBlockState();
		return modelOf(look).materialFlags(level, pos, look, random) | super.materialFlags(level, pos, state, random);
	}
}
