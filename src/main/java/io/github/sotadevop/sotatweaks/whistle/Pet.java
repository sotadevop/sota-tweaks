package io.github.sotadevop.sotatweaks.whistle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * One of the player's animals, as last seen: where it was and a snapshot of its data, so the
 * whistle can list it (and draw it) even when it is far away or in another dimension.
 *
 * @param respawnSeconds seconds until it comes back (Companions), or -1 when it is around
 */
public record Pet(UUID id, Identifier type, String name, ResourceKey<Level> dimension, BlockPos pos, CompoundTag snapshot,
		int respawnSeconds, java.util.Optional<net.minecraft.core.GlobalPos> home) {
	public static final Codec<Pet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Pet::id),
			Identifier.CODEC.fieldOf("type").forGetter(Pet::type),
			Codec.STRING.fieldOf("name").forGetter(Pet::name),
			ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Pet::dimension),
			BlockPos.CODEC.fieldOf("pos").forGetter(Pet::pos),
			CompoundTag.CODEC.fieldOf("snapshot").forGetter(Pet::snapshot),
			Codec.INT.optionalFieldOf("respawn_seconds", -1).forGetter(Pet::respawnSeconds),
			net.minecraft.core.GlobalPos.CODEC.optionalFieldOf("home").forGetter(Pet::home)
	).apply(instance, Pet::new));

	public Pet withRespawn(int seconds) {
		return new Pet(this.id, this.type, this.name, this.dimension, this.pos, this.snapshot, seconds, this.home);
	}

	public Pet withHome(net.minecraft.core.GlobalPos newHome) {
		return new Pet(this.id, this.type, this.name, this.dimension, this.pos, this.snapshot, this.respawnSeconds,
				java.util.Optional.ofNullable(newHome));
	}
}
