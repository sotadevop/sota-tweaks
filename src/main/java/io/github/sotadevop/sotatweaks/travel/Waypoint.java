package io.github.sotadevop.sotatweaks.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** A waypoint of the Dimension Globe: where, how it looks (an item and a dye color), and whether it is a favorite. */
public record Waypoint(UUID id, String name, ResourceKey<Level> dimension, BlockPos pos, float yaw, Identifier icon, int color,
		boolean favorite) {
	public static final int MAX_NAME = 32;

	public static final Codec<Waypoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Waypoint::id),
			Codec.STRING.fieldOf("name").forGetter(Waypoint::name),
			ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Waypoint::dimension),
			BlockPos.CODEC.fieldOf("pos").forGetter(Waypoint::pos),
			Codec.FLOAT.fieldOf("yaw").forGetter(Waypoint::yaw),
			Identifier.CODEC.fieldOf("icon").forGetter(Waypoint::icon),
			Codec.INT.fieldOf("color").forGetter(Waypoint::color),
			Codec.BOOL.fieldOf("favorite").forGetter(Waypoint::favorite)
	).apply(instance, Waypoint::new));

	public Waypoint withLook(String newName, Identifier newIcon, int newColor) {
		return new Waypoint(this.id, newName, this.dimension, this.pos, this.yaw, newIcon, newColor, this.favorite);
	}

	public Waypoint withFavorite(boolean newFavorite) {
		return new Waypoint(this.id, this.name, this.dimension, this.pos, this.yaw, this.icon, this.color, newFavorite);
	}
}
