package io.github.sotadevop.sotatweaks.equipment;

import com.mojang.serialization.Codec;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Which extra slots a player has hidden on their character model, as one bit per slot
 * (1 << ordinal). Hiding only changes the look; the item keeps working.
 *
 * <p>The choice lives in each player's client settings. The client sends it to the server (on join
 * and on every change); the server stores it on the player and syncs it to every client that can
 * see them, so other players see the same. Hiding the normal armor is different: that only
 * changes the player's own view and is never sent (see the client's EquipmentSlotsClient).
 */
public final class GearVisibility {
	public static final AttachmentType<Integer> HIDDEN = AttachmentRegistry.<Integer>builder()
			.persistent(Codec.INT)
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
			.copyOnDeath()
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "hidden_gear"));

	private static final int ALL = (1 << ExtraSlot.values().length) - 1;

	/** Client to server: the bits of the slots the player wants hidden. */
	public record SetHiddenPayload(int mask) implements CustomPacketPayload {
		public static final Type<SetHiddenPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "set_hidden_gear"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SetHiddenPayload> CODEC =
				ByteBufCodecs.VAR_INT.map(SetHiddenPayload::new, SetHiddenPayload::mask).cast();

		@Override
		public Type<SetHiddenPayload> type() {
			return TYPE;
		}
	}

	private GearVisibility() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SetHiddenPayload.TYPE, SetHiddenPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SetHiddenPayload.TYPE,
				(payload, context) -> context.player().setAttached(HIDDEN, payload.mask() & ALL));
	}

	public static int bit(ExtraSlot slot) {
		return 1 << slot.ordinal();
	}

	/** Whether this player has hidden the slot on their model. Works on both sides. */
	public static boolean hidden(Player player, ExtraSlot slot) {
		Integer mask = player.getAttached(HIDDEN);
		return mask != null && (mask & bit(slot)) != 0;
	}

	/** What to draw on the model for the slot: the item, or EMPTY when switched off or hidden. */
	public static ItemStack toDraw(Player player, ExtraSlot slot) {
		return hidden(player, slot) ? ItemStack.EMPTY : slot.getIfEnabled(player);
	}
}
