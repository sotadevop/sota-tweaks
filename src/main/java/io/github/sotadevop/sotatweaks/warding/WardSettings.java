package io.github.sotadevop.sotatweaks.warding;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * A Warding Stone's settings: how far the protected box reaches from the stone on each axis (the
 * box is centred on the stone, so X 16 means 16 blocks to both sides) and the block it is
 * disguised as (empty = its own look). Stored on the block and on the item, so a broken stone keeps
 * them.
 */
public record WardSettings(int x, int y, int z, Optional<Identifier> camouflage) {
	public static final int MAX = 128;
	public static final WardSettings DEFAULT = new WardSettings(16, 8, 16, Optional.empty());

	private static final Codec<WardSettings> RAW = RecordCodecBuilder.<WardSettings>create(instance -> instance.group(
			Codec.INT.fieldOf("x").forGetter(WardSettings::x),
			Codec.INT.fieldOf("y").forGetter(WardSettings::y),
			Codec.INT.fieldOf("z").forGetter(WardSettings::z),
			Identifier.CODEC.optionalFieldOf("camouflage").forGetter(WardSettings::camouflage)
	).apply(instance, WardSettings::new));
	public static final Codec<WardSettings> CODEC = RAW.xmap(WardSettings::clamped, settings -> settings);

	public static final StreamCodec<ByteBuf, WardSettings> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, WardSettings::x,
			ByteBufCodecs.VAR_INT, WardSettings::y,
			ByteBufCodecs.VAR_INT, WardSettings::z,
			ByteBufCodecs.optional(Identifier.STREAM_CODEC), WardSettings::camouflage,
			WardSettings::new);

	/** The same settings with every size between 0 and {@link #MAX}. */
	public WardSettings clamped() {
		return new WardSettings(Math.clamp(this.x, 0, MAX), Math.clamp(this.y, 0, MAX), Math.clamp(this.z, 0, MAX), this.camouflage);
	}

	public WardSettings withSize(int x, int y, int z) {
		return new WardSettings(x, y, z, this.camouflage).clamped();
	}

	public WardSettings withCamouflage(Optional<Identifier> camouflage) {
		return new WardSettings(this.x, this.y, this.z, camouflage);
	}
}
