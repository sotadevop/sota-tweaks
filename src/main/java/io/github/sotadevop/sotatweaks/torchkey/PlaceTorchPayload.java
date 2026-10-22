package io.github.sotadevop.sotatweaks.torchkey;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Sent by the client when the Torch Key is pressed. It carries nothing: the server works out where
 * the player looks and which torch to use itself, so a modified client can't place torches out of
 * reach or from somewhere else.
 */
public record PlaceTorchPayload() implements CustomPacketPayload {
	public static final Type<PlaceTorchPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "place_torch"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlaceTorchPayload> CODEC = StreamCodec.unit(new PlaceTorchPayload());

	@Override
	public Type<PlaceTorchPayload> type() {
		return TYPE;
	}
}
