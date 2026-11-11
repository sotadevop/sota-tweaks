package io.github.sotadevop.sotatweaks.client.warding;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.warding.WardSettings;
import io.github.sotadevop.sotatweaks.warding.WardingPayloads;
import io.github.sotadevop.sotatweaks.warding.WardingStone;
import io.github.sotadevop.sotatweaks.warding.WardingStoneBlockEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side of the Warding Stone: its camouflage model, its screen, and the outline of the
 * protected box. The box shows while the stone's screen is open (with the values being edited) and
 * while you hold a Warding Stone (for every stone nearby, which also helps finding hidden ones).
 */
public final class WardingClient {
	/** Light blue edges for the protected box; the stone itself gets a brighter frame. */
	private static final GizmoStyle AREA = GizmoStyle.stroke(0xFF5AB4FF, 2.0f);
	private static final GizmoStyle STONE = GizmoStyle.stroke(0xFFFFFFFF, 2.5f);
	/** Chunks around the player searched for stones while holding one (stones reach up to 128 blocks). */
	private static final int SEARCH_CHUNKS = 10;

	/** Stones near the player, refreshed twice a second while one is held. */
	private static final List<Placed> NEARBY = new ArrayList<>();
	private static boolean drawFailed;

	private record Placed(BlockPos pos, WardSettings settings) {
	}

	private WardingClient() {
	}

	public static void register() {
		ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register(
				(model, ctx) -> ctx.state().is(WardingStone.BLOCK) ? new CamouflageModel(model) : model));
		ClientPlayNetworking.registerGlobalReceiver(WardingPayloads.Open.TYPE,
				(payload, context) -> Minecraft.getInstance().setScreenAndShow(new WardingScreen(payload.pos(), payload.settings())));
		ClientTickEvents.END_CLIENT_TICK.register(WardingClient::tick);
		LevelRenderEvents.BEFORE_GIZMOS.register(context -> draw());
	}

	private static boolean holding(Minecraft mc) {
		return mc.player != null && (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(WardingStone.ITEM)
				|| mc.player.getItemInHand(InteractionHand.OFF_HAND).is(WardingStone.ITEM));
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || mc.player.tickCount % 10 != 0) {
			return;
		}
		NEARBY.clear();
		if (!holding(mc)) {
			return;
		}
		ClientLevel level = mc.level;
		int cx = SectionPos.blockToSectionCoord(mc.player.getBlockX());
		int cz = SectionPos.blockToSectionCoord(mc.player.getBlockZ());
		for (int x = cx - SEARCH_CHUNKS; x <= cx + SEARCH_CHUNKS; x++) {
			for (int z = cz - SEARCH_CHUNKS; z <= cz + SEARCH_CHUNKS; z++) {
				LevelChunk chunk = level.getChunkSource().getChunk(x, z, false);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (be instanceof WardingStoneBlockEntity stone) {
						NEARBY.add(new Placed(stone.getBlockPos(), stone.settings()));
					}
				}
			}
		}
	}

	private static void draw() {
		if (drawFailed) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		try {
			if (mc.gui.screen() instanceof WardingScreen screen) {
				box(screen.pos(), screen.settings());
			} else if (holding(mc)) {
				for (Placed placed : NEARBY) {
					box(placed.pos(), placed.settings());
				}
			}
		} catch (RuntimeException e) {
			// Gizmos are vanilla internals; if they change, lose the outline rather than the game.
			drawFailed = true;
			SotaTweaks.LOGGER.warn("[Sota Tweaks] Warding Stone outline could not be drawn and is switched off", e);
		}
	}

	private static void box(BlockPos pos, WardSettings settings) {
		AABB area = new AABB(pos.getX() - settings.x(), pos.getY() - settings.y(), pos.getZ() - settings.z(),
				pos.getX() + settings.x() + 1, pos.getY() + settings.y() + 1, pos.getZ() + settings.z() + 1);
		Gizmos.cuboid(area, AREA);
		Gizmos.cuboid(pos, STONE);
	}
}
