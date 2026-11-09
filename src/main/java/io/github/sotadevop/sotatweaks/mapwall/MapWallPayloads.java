package io.github.sotadevop.sotatweaks.mapwall;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The map wall's two messages: the server opens the screen, the screen asks the server to build. */
public final class MapWallPayloads {
	private MapWallPayloads() {
	}

	/**
	 * Server to client: open the map wall screen.
	 *
	 * @param frame    the clicked frame (entity id), sent back with {@link Build}
	 * @param width    frames per row
	 * @param height   rows
	 * @param originX  suggested top-left map cell (map grid at {@code scale})
	 * @param originZ  suggested top-left map cell
	 * @param scale    0 (1 block per pixel) to 4
	 * @param existing whether the wall already shows maps (then the origin is the old one)
	 * @param cost     empty maps needed: one per frame that has no map of this wall yet
	 * @param have     empty maps the player carries
	 * @param playerX  the player's block position, to mark him on the grid
	 * @param playerZ  the player's block position
	 */
	public record Open(int frame, int width, int height, int originX, int originZ, int scale, boolean existing, int cost, int have,
			int playerX, int playerZ, Maps3D maps3d) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "map_wall_open"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of(
				(buf, p) -> {
					for (int v : new int[] {p.frame, p.width, p.height, p.originX, p.originZ, p.scale, p.existing ? 1 : 0, p.cost, p.have,
							p.playerX, p.playerZ, p.maps3d.installed ? 1 : 0, p.maps3d.rendering3D ? 1 : 0, p.maps3d.startY, p.maps3d.minY,
							p.maps3d.maxY}) {
						ByteBufCodecs.VAR_INT.encode(buf, v);
					}
				},
				buf -> {
					int[] v = new int[16];
					for (int i = 0; i < v.length; i++) {
						v[i] = ByteBufCodecs.VAR_INT.decode(buf);
					}
					return new Open(v[0], v[1], v[2], v[3], v[4], v[5], v[6] != 0, v[7], v[8], v[9], v[10],
							new Maps3D(v[11] != 0, v[12] != 0, v[13], v[14], v[15]));
				});

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/**
	 * The 3D Maps settings for the whole wall (from its first map), when 3D Maps is installed.
	 *
	 * @param startY the level the 3D model starts at; {@code minY}/{@code maxY} its range
	 */
	public record Maps3D(boolean installed, boolean rendering3D, int startY, int minY, int maxY) {
		public static final Maps3D NONE = new Maps3D(false, true, 0, 0, 0);
	}

	/** Client to server: fill the wall with the chosen area (top-left map cell) and zoom, and set its 3D Maps settings. */
	public record Build(int frame, int originX, int originZ, int scale, boolean rendering3D, int startY) implements CustomPacketPayload {
		public static final Type<Build> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "map_wall_build"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Build> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Build::frame,
				ByteBufCodecs.VAR_INT, Build::originX,
				ByteBufCodecs.VAR_INT, Build::originZ,
				ByteBufCodecs.VAR_INT, Build::scale,
				ByteBufCodecs.BOOL, Build::rendering3D,
				ByteBufCodecs.VAR_INT, Build::startY,
				Build::new);

		@Override
		public Type<Build> type() {
			return TYPE;
		}
	}

	/** Client to server: 3D Maps' 2D/3D and start level for the whole wall, applied right away. */
	public record Settings(int frame, boolean rendering3D, int startY) implements CustomPacketPayload {
		public static final Type<Settings> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "map_wall_settings"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Settings> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Settings::frame,
				ByteBufCodecs.BOOL, Settings::rendering3D,
				ByteBufCodecs.VAR_INT, Settings::startY,
				Settings::new);

		@Override
		public Type<Settings> type() {
			return TYPE;
		}
	}
}
