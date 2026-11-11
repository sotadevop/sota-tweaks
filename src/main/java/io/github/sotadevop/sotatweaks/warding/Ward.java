package io.github.sotadevop.sotatweaks.warding;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

/** A placed Warding Stone as the level remembers it: where it is and how far it reaches. */
public record Ward(BlockPos pos, int x, int y, int z) {
	public static final Codec<Ward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Ward::pos),
			Codec.INT.fieldOf("x").forGetter(Ward::x),
			Codec.INT.fieldOf("y").forGetter(Ward::y),
			Codec.INT.fieldOf("z").forGetter(Ward::z)
	).apply(instance, Ward::new));

	public boolean covers(BlockPos target) {
		return Math.abs(target.getX() - this.pos.getX()) <= this.x
				&& Math.abs(target.getY() - this.pos.getY()) <= this.y
				&& Math.abs(target.getZ() - this.pos.getZ()) <= this.z;
	}
}
