package io.github.sotadevop.sotatweaks.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

/**
 * Everything the globe screen asks the server to do. The server checks it (the player must carry a
 * globe) and changes the player's waypoint list, which is synced back to them.
 *
 * @param move for MOVE: -1 up, +1 down; within the same dimension, or among favorites when {@code favorites}
 */
public record WaypointPayload(Action action, UUID id, String name, Identifier icon, int color, int move, boolean favorites)
		implements CustomPacketPayload {
	public enum Action { ADD, EDIT, DELETE, MOVE, FAVORITE, TRAVEL }

	public static final Type<WaypointPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "waypoint"));
	private static final UUID NONE = new UUID(0, 0);
	private static final Identifier NO_ICON = Identifier.withDefaultNamespace("air");

	private static final Codec<WaypointPayload> DATA = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.xmap(Action::valueOf, Action::name).fieldOf("action").forGetter(WaypointPayload::action),
			UUIDUtil.CODEC.fieldOf("id").forGetter(WaypointPayload::id),
			Codec.STRING.fieldOf("name").forGetter(WaypointPayload::name),
			Identifier.CODEC.fieldOf("icon").forGetter(WaypointPayload::icon),
			Codec.INT.fieldOf("color").forGetter(WaypointPayload::color),
			Codec.INT.fieldOf("move").forGetter(WaypointPayload::move),
			Codec.BOOL.fieldOf("favorites").forGetter(WaypointPayload::favorites)
	).apply(instance, WaypointPayload::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, WaypointPayload> CODEC = ByteBufCodecs.fromCodec(DATA).cast();

	public static WaypointPayload add(String name, Identifier icon, int color) {
		return new WaypointPayload(Action.ADD, NONE, name, icon, color, 0, false);
	}

	public static WaypointPayload edit(UUID id, String name, Identifier icon, int color) {
		return new WaypointPayload(Action.EDIT, id, name, icon, color, 0, false);
	}

	public static WaypointPayload simple(Action action, UUID id) {
		return new WaypointPayload(action, id, "", NO_ICON, 0, 0, false);
	}

	public static WaypointPayload move(UUID id, int direction, boolean favorites) {
		return new WaypointPayload(Action.MOVE, id, "", NO_ICON, 0, direction, favorites);
	}

	@Override
	public Type<WaypointPayload> type() {
		return TYPE;
	}
}
