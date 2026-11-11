package io.github.sotadevop.sotatweaks.warding;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The Warding Stone's two messages: the server opens its screen, the screen sends new settings. */
public final class WardingPayloads {
	private WardingPayloads() {
	}

	/** Server to client: open the screen of the stone at {@code pos}. */
	public record Open(BlockPos pos, WardSettings settings) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "warding_open"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Open::pos,
				WardSettings.STREAM_CODEC, Open::settings,
				Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/** Client to server: new settings for the stone at {@code pos}, applied right away. */
	public record Update(BlockPos pos, WardSettings settings) implements CustomPacketPayload {
		public static final Type<Update> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "warding_update"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Update::pos,
				WardSettings.STREAM_CODEC, Update::settings,
				Update::new);

		@Override
		public Type<Update> type() {
			return TYPE;
		}
	}
}
