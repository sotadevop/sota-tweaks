package io.github.sotadevop.sotatweaks.mapwall;

import com.mojang.serialization.Codec;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Map wall: right-click a rectangle of item frames (on a wall or the floor) while holding an empty
 * map, pick the area on the screen, and every frame gets the right normal vanilla map, filled from
 * the world straight away (only chunks that are loaded; the rest fills in later). 3D Maps then shows
 * them in 3D by itself.
 *
 * <ul>
 * <li>Each map remembers its map cell ({@code sotatweaks_wall} in its custom data), so the wall
 * remembers its area: right-clicking it again opens the screen on the same area.</li>
 * <li>Changing the area or zoom replaces the maps for free (the old ones are gone); an expanded
 * wall keeps the maps that stay where they are and only costs an empty map per new frame.</li>
 * <li>The maps of all walls are refilled one after another while the game runs, so areas you
 * explore later show up without carrying the maps.</li>
 * </ul>
 */
public final class MapWall {
	public static final int MAX_FRAMES = 32;
	public static final int MAX_SCALE = 4;
	private static final String TAG = "sotatweaks_wall";
	private static final int REFILL_INTERVAL = 10;

	/** Map ids of all wall maps, refilled in turn. Kept on the Overworld. */
	public static final AttachmentType<List<Integer>> TRACKED = AttachmentRegistry.<List<Integer>>builder()
			.persistent(Codec.INT.listOf())
			.initializer(List::of)
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "map_wall_maps"));

	private static int refillCursor;

	private MapWall() {
	}

	/** The frames of a wall: {@code frames[row][column]}, the top-left first, as seen from the front. */
	record Wall(ItemFrame[][] frames, int width, int height) {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(MapWallPayloads.Open.TYPE, MapWallPayloads.Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MapWallPayloads.Build.TYPE, MapWallPayloads.Build.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(MapWallPayloads.Settings.TYPE, MapWallPayloads.Settings.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(MapWallPayloads.Settings.TYPE,
				(payload, context) -> applyMaps3D(context.player(), payload.frame(), payload.rendering3D(), payload.startY()));
		ServerPlayNetworking.registerGlobalReceiver(MapWallPayloads.Build.TYPE,
				(payload, context) -> {
					build(context.player(), payload.frame(), payload.originX(), payload.originZ(), payload.scale());
					applyMaps3D(context.player(), payload.frame(), payload.rendering3D(), payload.startY());
				});
		// Before other mods' handlers: 3D Maps also reacts to right-clicking a framed map (its own menu),
		// and its handler would otherwise run first. Ours only reacts with an empty map in hand.
		Identifier early = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "map_wall_first");
		UseEntityCallback.EVENT.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		UseEntityCallback.EVENT.register(early, (player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(entity instanceof ItemFrame frame) || !player.getMainHandItem().is(Items.MAP)
					|| !SotaTweaksConfig.get().mapWall.enabled) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				open(serverPlayer, frame);
			}
			return InteractionResult.SUCCESS;
		});
		ServerTickEvents.END_SERVER_TICK.register(MapWall::refillNext);
	}

	/** Finds the wall around a frame, or null (with a message) if it isn't a full rectangle. */
	static Wall find(ServerPlayer player, ItemFrame start) {
		Direction facing = start.getDirection();
		if (facing == Direction.DOWN) {
			player.sendSystemMessage(Component.translatable("sotatweaks.mapwall.ceiling"));
			return null;
		}
		// Column and row directions as seen from the front. Floor: columns go east, rows south (north at the top).
		Direction right = facing == Direction.UP ? Direction.EAST : facing.getCounterClockWise();
		Direction down = facing == Direction.UP ? Direction.SOUTH : Direction.DOWN;
		Map<BlockPos, ItemFrame> plane = new HashMap<>();
		AABB area = start.getBoundingBox().inflate(MAX_FRAMES);
		for (ItemFrame frame : start.level().getEntitiesOfClass(ItemFrame.class, area, f -> f.getDirection() == facing)) {
			plane.put(frame.blockPosition(), frame);
		}
		BlockPos origin = start.blockPosition();
		// Walk to the top-left corner, then measure.
		while (plane.containsKey(origin.relative(right.getOpposite()))) {
			origin = origin.relative(right.getOpposite());
		}
		while (plane.containsKey(origin.relative(down.getOpposite()))) {
			origin = origin.relative(down.getOpposite());
		}
		int width = 0;
		while (width < MAX_FRAMES && plane.containsKey(origin.relative(right, width))) {
			width++;
		}
		int height = 0;
		while (height < MAX_FRAMES && plane.containsKey(origin.relative(down, height))) {
			height++;
		}
		ItemFrame[][] frames = new ItemFrame[height][width];
		for (int row = 0; row < height; row++) {
			for (int column = 0; column < width; column++) {
				ItemFrame frame = plane.get(origin.relative(down, row).relative(right, column));
				if (frame == null) {
					player.sendSystemMessage(Component.translatable("sotatweaks.mapwall.notrectangle"));
					return null;
				}
				frames[row][column] = frame;
			}
		}
		return new Wall(frames, width, height);
	}

	/** The map cell and scale a frame's wall map shows, or null: {x, z, scale}. */
	static int[] cell(ItemFrame frame) {
		ItemStack stack = frame.getItem();
		if (!stack.is(Items.FILLED_MAP)) {
			return null;
		}
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null) {
			return null;
		}
		CompoundTag tag = data.copyTag().getCompoundOrEmpty(TAG);
		if (tag.isEmpty()) {
			return null;
		}
		return new int[] {tag.getIntOr("x", 0), tag.getIntOr("z", 0), tag.getIntOr("scale", 0)};
	}

	private static int cost(Wall wall) {
		int cost = 0;
		for (ItemFrame[] row : wall.frames) {
			for (ItemFrame frame : row) {
				if (cell(frame) == null) {
					cost++;
				}
			}
		}
		return cost;
	}

	private static int emptyMaps(ServerPlayer player) {
		return player.getInventory().countItem(Items.MAP);
	}

	static void open(ServerPlayer player, ItemFrame clicked) {
		Wall wall = find(player, clicked);
		if (wall == null) {
			return;
		}
		int scale = 0;
		int originX;
		int originZ;
		boolean existing = false;
		int[] known = null;
		int knownRow = 0;
		int knownColumn = 0;
		for (int row = 0; row < wall.height && known == null; row++) {
			for (int column = 0; column < wall.width && known == null; column++) {
				known = cell(wall.frames[row][column]);
				knownRow = row;
				knownColumn = column;
			}
		}
		if (known != null) {
			// The wall's area: its maps keep their cells, so a bigger wall grows around the old one.
			existing = true;
			scale = known[2];
			originX = known[0] - knownColumn;
			originZ = known[1] - knownRow;
		} else {
			int size = 128 << scale;
			originX = Math.floorDiv(player.getBlockX() + 64, size) - wall.width / 2;
			originZ = Math.floorDiv(player.getBlockZ() + 64, size) - wall.height / 2;
		}
		ServerPlayNetworking.send(player, new MapWallPayloads.Open(clicked.getId(), wall.width, wall.height, originX, originZ, scale,
				existing, cost(wall), emptyMaps(player), player.getBlockX(), player.getBlockZ(), Maps3DBridge.read(wall.frames[0][0])));
	}

	/** Fills the wall: frames that already show their cell keep their map; others get a new one. */
	public static void build(ServerPlayer player, int frameId, int originX, int originZ, int scale) {
		if (!SotaTweaksConfig.get().mapWall.enabled || !(player.level().getEntity(frameId) instanceof ItemFrame clicked)
				|| player.distanceToSqr(clicked) > 64 * 64) {
			return;
		}
		scale = Math.clamp(scale, 0, MAX_SCALE);
		Wall wall = find(player, clicked);
		if (wall == null) {
			return;
		}
		for (ItemFrame[] row : wall.frames) {
			for (ItemFrame frame : row) {
				if (!frame.getItem().isEmpty() && cell(frame) == null) {
					player.sendSystemMessage(Component.translatable("sotatweaks.mapwall.occupied"));
					return;
				}
			}
		}
		int cost = cost(wall);
		if (!player.isCreative()) {
			if (emptyMaps(player) < cost) {
				player.sendSystemMessage(Component.translatable("sotatweaks.mapwall.needmaps", cost));
				return;
			}
			removeEmptyMaps(player, cost);
		}
		ServerLevel level = player.level();
		int size = 128 << scale;
		List<Integer> tracked = new ArrayList<>(level.getServer().overworld().getAttachedOrCreate(TRACKED));
		for (int row = 0; row < wall.height; row++) {
			for (int column = 0; column < wall.width; column++) {
				ItemFrame frame = wall.frames[row][column];
				int x = originX + column;
				int z = originZ + row;
				int[] old = cell(frame);
				if (old != null && old[0] == x && old[1] == z && old[2] == scale) {
					continue;
				}
				MapId oldId = frame.getItem().get(DataComponents.MAP_ID);
				if (oldId != null) {
					tracked.remove((Integer) oldId.id());
				}
				ItemStack map = MapItem.create(level, x * size - 64 + size / 2, z * size - 64 + size / 2, (byte) scale, true, false);
				CompoundTag tag = new CompoundTag();
				tag.putInt("x", x);
				tag.putInt("z", z);
				tag.putInt("scale", scale);
				CompoundTag root = new CompoundTag();
				root.put(TAG, tag);
				map.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
				MapId id = map.get(DataComponents.MAP_ID);
				MapItemSavedData data = MapItem.getSavedData(map, level);
				if (id != null && data != null) {
					fill(level, data);
					tracked.add(id.id());
				}
				frame.setItem(map, true);
				frame.setRotation(0);
			}
		}
		level.getServer().overworld().setAttached(TRACKED, List.copyOf(tracked));
		player.sendSystemMessage(Component.translatable("sotatweaks.mapwall.done", wall.width, wall.height));
	}

	private static void removeEmptyMaps(ServerPlayer player, int count) {
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize() && count > 0; i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.is(Items.MAP)) {
				int take = Math.min(count, stack.getCount());
				stack.shrink(take);
				count -= take;
			}
		}
	}

	/**
	 * Draws the map from the world, like vanilla does while you hold it, but for the whole map at
	 * once and only from loaded chunks (nothing is generated or loaded, so it can't lag).
	 */
	static void fill(ServerLevel level, MapItemSavedData data) {
		if (!data.dimension.equals(level.dimension())) {
			return;
		}
		int step = 1 << data.scale;
		int startX = data.centerX - 64 * step;
		int startZ = data.centerZ - 64 * step;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int px = 0; px < 128; px++) {
			int previousHeight = Integer.MIN_VALUE;
			for (int pz = -1; pz < 128; pz++) {
				int x = startX + px * step;
				int z = startZ + pz * step;
				LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
				if (chunk == null) {
					previousHeight = Integer.MIN_VALUE;
					continue;
				}
				int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
				BlockState state;
				do {
					pos.set(x, y, z);
					state = chunk.getBlockState(pos);
					y--;
				} while (state.getMapColor(level, pos) == MapColor.NONE && y > level.getMinY());
				int height = y + 1;
				int depth = 0;
				if (!state.getFluidState().isEmpty()) {
					// Water: count the depth for the shading, like vanilla.
					int below = y;
					while (below > level.getMinY() && !chunk.getBlockState(pos.set(x, below, z)).getFluidState().isEmpty() && depth < 10) {
						below--;
						depth++;
					}
				}
				if (pz >= 0) {
					MapColor color = state.getMapColor(level, pos.set(x, height, z));
					MapColor.Brightness brightness;
					if (color == MapColor.WATER) {
						brightness = depth < 2 ? MapColor.Brightness.HIGH : depth < 5 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW;
					} else if (previousHeight == Integer.MIN_VALUE || height == previousHeight) {
						brightness = MapColor.Brightness.NORMAL;
					} else {
						brightness = height > previousHeight ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
					}
					data.updateColor(px, pz, color.getPackedId(brightness));
				}
				previousHeight = height;
			}
		}
	}

	/** Refills one wall map every {@value #REFILL_INTERVAL} ticks, in turn. */
	private static void refillNext(MinecraftServer server) {
		if (server.getTickCount() % REFILL_INTERVAL != 0 || !SotaTweaksConfig.get().mapWall.enabled) {
			return;
		}
		List<Integer> tracked = server.overworld().getAttachedOrCreate(TRACKED);
		if (tracked.isEmpty()) {
			return;
		}
		refillCursor = (refillCursor + 1) % tracked.size();
		MapId id = new MapId(tracked.get(refillCursor));
		MapItemSavedData data = server.overworld().getMapData(id);
		if (data == null) {
			return;
		}
		ServerLevel level = server.getLevel(data.dimension);
		if (level != null) {
			fill(level, data);
		}
	}


	/** 3D Maps: the same 2D/3D choice and start level on every frame of the wall. */
	static void applyMaps3D(ServerPlayer player, int frameId, boolean rendering3D, int startY) {
		if (!Maps3DBridge.INSTALLED || !(player.level().getEntity(frameId) instanceof ItemFrame clicked)) {
			return;
		}
		Wall wall = find(player, clicked);
		if (wall == null) {
			return;
		}
		for (ItemFrame[] row : wall.frames) {
			for (ItemFrame frame : row) {
				Maps3DBridge.write(frame, rendering3D, startY);
			}
		}
	}
}
