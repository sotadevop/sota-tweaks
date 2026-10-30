package io.github.sotadevop.sotatweaks.sleep;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/**
 * Sleep anytime: beds work during the day too, and the sleep screen lets you choose to wake up in the
 * morning or at night. The last choice made in a dimension counts (sleeping players share the night).
 * Without a choice: morning when it is dark, night when it is bright.
 */
public final class SleepChoice {
	public record Payload(boolean night) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "sleep_choice"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = ByteBufCodecs.BOOL.map(Payload::new, Payload::night).cast();

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	private static final Map<ResourceKey<Level>, Boolean> CHOICES = new HashMap<>();

	private SleepChoice() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) ->
				CHOICES.put(context.player().level().dimension(), payload.night()));
	}

	/** Whether this level should skip to night (and the choice is used up). */
	public static boolean takeNight(Level level) {
		Boolean night = CHOICES.remove(level.dimension());
		return night != null ? night : !isDark(level);
	}

	/** Vanilla's "dark enough to sleep" test. */
	public static boolean isDark(Level level) {
		return BedRule.Rule.WHEN_DARK.test(level);
	}
}
