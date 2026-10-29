package io.github.sotadevop.sotatweaks.backpack;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sent by the backpack's sort button. Carries nothing: the server sorts the backpack the player wears. */
public record SortBackpackPayload() implements CustomPacketPayload {
	public static final Type<SortBackpackPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "sort_backpack"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SortBackpackPayload> CODEC = StreamCodec.unit(new SortBackpackPayload());

	@Override
	public Type<SortBackpackPayload> type() {
		return TYPE;
	}
}
