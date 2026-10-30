package io.github.sotadevop.sotatweaks.travel;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Dimension Globe: waypoints set at your position (name, icon item, dye color), sorted by you,
 * and free travel to any of them in any dimension. Waypoints belong to the player (a saved
 * attachment, synced only to them); travel needs a globe in the inventory and has a one second
 * guard against double clicks.
 */
public final class DimensionGlobe {
	public static final ResourceKey<Item> KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "dimension_globe"));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY,
			new DimensionGlobeItem(new Item.Properties().setId(KEY).stacksTo(1).rarity(Rarity.UNCOMMON)));

	public static final AttachmentType<List<Waypoint>> WAYPOINTS = AttachmentRegistry.<List<Waypoint>>builder()
			.persistent(Waypoint.CODEC.listOf())
			.syncWith(ByteBufCodecs.fromCodec(Waypoint.CODEC.listOf()).cast(), AttachmentSyncPredicate.targetOnly())
			.copyOnDeath()
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "waypoints"));

	private static final int MAX_WAYPOINTS = 256;
	private static final long TRAVEL_GUARD_TICKS = 20;
	private static final Map<UUID, Long> LAST_TRAVEL = new HashMap<>();

	private DimensionGlobe() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(ITEM));
		PayloadTypeRegistry.serverboundPlay().register(WaypointPayload.TYPE, WaypointPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WaypointPayload.TYPE, (payload, context) -> handle(context.player(), payload));
	}

	public static List<Waypoint> waypoints(net.minecraft.world.entity.player.Player player) {
		List<Waypoint> list = player.getAttached(WAYPOINTS);
		return list == null ? List.of() : list;
	}

	public static boolean carries(ServerPlayer player) {
		return io.github.sotadevop.sotatweaks.backpack.Backpack.carries(player, stack -> stack.is(ITEM));
	}

	static void handle(ServerPlayer player, WaypointPayload payload) {
		if (!SotaTweaksConfig.get().dimensionGlobe.enabled || !carries(player)) {
			return;
		}
		List<Waypoint> list = new ArrayList<>(waypoints(player));
		int index = indexOf(list, payload.id());
		String name = payload.name().strip();
		if (name.length() > Waypoint.MAX_NAME) {
			name = name.substring(0, Waypoint.MAX_NAME);
		}
		int color = Math.clamp(payload.color(), 0, DyeColor.values().length - 1);
		boolean validLook = !name.isEmpty() && BuiltInRegistries.ITEM.containsKey(payload.icon())
				&& !new ItemStack(BuiltInRegistries.ITEM.getValue(payload.icon())).isEmpty();
		switch (payload.action()) {
			case ADD -> {
				if (!validLook || list.size() >= MAX_WAYPOINTS) {
					return;
				}
				list.add(new Waypoint(UUID.randomUUID(), name, player.level().dimension(), player.blockPosition(), player.getYRot(),
						payload.icon(), color, false));
			}
			case EDIT -> {
				if (index < 0 || !validLook) {
					return;
				}
				list.set(index, list.get(index).withLook(name, payload.icon(), color));
			}
			case DELETE -> {
				if (index < 0) {
					return;
				}
				list.remove(index);
			}
			case FAVORITE -> {
				if (index < 0) {
					return;
				}
				list.set(index, list.get(index).withFavorite(!list.get(index).favorite()));
			}
			case MOVE -> {
				if (index < 0 || !move(list, index, Integer.signum(payload.move()), payload.favorites())) {
					return;
				}
			}
			case TRAVEL -> {
				if (index >= 0) {
					travel(player, list.get(index));
				}
				return;
			}
		}
		player.setAttached(WAYPOINTS, List.copyOf(list));
	}

	private static int indexOf(List<Waypoint> list, UUID id) {
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i).id().equals(id)) {
				return i;
			}
		}
		return -1;
	}

	/** Swaps with the next waypoint in the same tab (same dimension, or among favorites). */
	private static boolean move(List<Waypoint> list, int index, int direction, boolean favorites) {
		Waypoint moving = list.get(index);
		for (int i = index + direction; i >= 0 && i < list.size(); i += direction) {
			Waypoint other = list.get(i);
			if (favorites ? other.favorite() : other.dimension().equals(moving.dimension())) {
				list.set(i, moving);
				list.set(index, other);
				return true;
			}
		}
		return false;
	}

	private static void travel(ServerPlayer player, Waypoint waypoint) {
		long now = player.level().getServer().overworld().getGameTime();
		Long last = LAST_TRAVEL.get(player.getUUID());
		if (last != null && now - last < TRAVEL_GUARD_TICKS && now >= last) {
			return;
		}
		ServerLevel target = player.level().getServer().getLevel(waypoint.dimension());
		if (target == null) {
			player.sendOverlayMessage(Component.translatable("sotatweaks.globe.no_dimension"));
			return;
		}
		LAST_TRAVEL.put(player.getUUID(), now);
		playSound(player);
		Vec3 spot = Vec3.atBottomCenterOf(waypoint.pos());
		ServerPlayer arrived = player.teleport(new TeleportTransition(target, spot, Vec3.ZERO, waypoint.yaw(), player.getXRot(),
				TeleportTransition.DO_NOTHING));
		if (arrived != null) {
			arrived.resetFallDistance();
			playSound(arrived);
		}
	}

	private static void playSound(ServerPlayer player) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
	}
}
