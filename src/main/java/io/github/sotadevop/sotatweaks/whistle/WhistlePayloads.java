package io.github.sotadevop.sotatweaks.whistle;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.UUID;

/** The whistle's packets: the client asks for the list, the server sends it, the client calls one animal. */
public final class WhistlePayloads {
	private WhistlePayloads() {
	}

	public record RequestPets() implements CustomPacketPayload {
		public static final Type<RequestPets> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "request_pets"));
		public static final StreamCodec<RegistryFriendlyByteBuf, RequestPets> CODEC = StreamCodec.unit(new RequestPets());

		@Override
		public Type<RequestPets> type() {
			return TYPE;
		}
	}

	public record PetList(List<Pet> pets) implements CustomPacketPayload {
		public static final Type<PetList> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "pet_list"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PetList> CODEC =
				ByteBufCodecs.fromCodec(Pet.CODEC.listOf()).map(PetList::new, PetList::pets).cast();

		@Override
		public Type<PetList> type() {
			return TYPE;
		}
	}

	/** Set the animal's home to where the player stands, or send it there. */
	public record Home(UUID id, boolean send) implements CustomPacketPayload {
		public static final Type<Home> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "pet_home"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Home> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Home::id, ByteBufCodecs.BOOL, Home::send, Home::new).cast();

		@Override
		public Type<Home> type() {
			return TYPE;
		}
	}

	public record Summon(UUID id) implements CustomPacketPayload {
		public static final Type<Summon> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "summon_pet"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Summon> CODEC = UUIDUtil.STREAM_CODEC.map(Summon::new, Summon::id).cast();

		@Override
		public Type<Summon> type() {
			return TYPE;
		}
	}
}
