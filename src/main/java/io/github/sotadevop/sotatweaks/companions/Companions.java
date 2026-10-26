package io.github.sotadevop.sotatweaks.companions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Companions: animals you own (tamed wolves, cats and parrots, tamed horses, donkeys, mules, llamas,
 * camels, ...) don't die. When one would die, it is saved with everything it has (name, collar,
 * armor, saddle, chest, sitting) and removed without dropping anything; after the set delay it
 * comes back next to its owner. Only a direct hit by the owner (sword, fist) kills it for good.
 *
 * <p>"Owned" is what the game itself says: the entity implements OwnableEntity and has an owner.
 * Waiting companions are stored with the world (an attachment on the Overworld), so they survive a
 * restart, and wait for their owner to be online.
 */
public final class Companions {
	/** A companion waiting to come back. */
	public record Pending(UUID owner, CompoundTag entity, long readyAt) {
		public static final Codec<Pending> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("owner").forGetter(Pending::owner),
				CompoundTag.CODEC.fieldOf("entity").forGetter(Pending::entity),
				Codec.LONG.fieldOf("ready_at").forGetter(Pending::readyAt)
		).apply(instance, Pending::new));
	}

	public static final AttachmentType<List<Pending>> PENDING = AttachmentRegistry.<List<Pending>>builder()
			.persistent(Pending.CODEC.listOf())
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "pending_companions"));

	private static final int CHECK_INTERVAL = 20;
	private static final int TICKS_PER_SECOND = 20;
	private static final int SEARCH_RADIUS = 3;

	private Companions() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DEATH.register(Companions::allowDeath);
		ServerTickEvents.END_SERVER_TICK.register(Companions::tick);
	}

	/** The owner of an owned entity, or null. */
	public static UUID ownerOf(LivingEntity entity) {
		if (entity instanceof OwnableEntity ownable) {
			EntityReference<LivingEntity> owner = ownable.getOwnerReference();
			return owner != null ? owner.getUUID() : null;
		}
		return null;
	}

	/** The companions waiting to come back, in the whole world. */
	public static List<Pending> pending(MinecraftServer server) {
		List<Pending> list = server.overworld().getAttached(PENDING);
		return list != null ? list : List.of();
	}

	private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
		if (!SotaTweaksConfig.get().companions.enabled || !(entity.level() instanceof ServerLevel level)) {
			return true;
		}
		UUID owner = ownerOf(entity);
		if (owner == null) {
			return true;
		}
		Entity direct = source.getDirectEntity();
		if (direct != null && owner.equals(direct.getUUID())) {
			return true; // The owner hit it themselves: it really dies.
		}

		// Saved healthy and calm, so it doesn't come back burning or poisoned.
		entity.setHealth(entity.getMaxHealth());
		entity.clearFire();
		entity.removeAllEffects();
		entity.setDeltaMovement(Vec3.ZERO);
		entity.resetFallDistance();
		entity.ejectPassengers();
		entity.stopRiding();
		if (entity instanceof Leashable leashable) {
			leashable.dropLeash(); // The lead drops here, like when a lead breaks.
		}
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		if (!entity.saveAsPassenger(output)) {
			return true;
		}
		MinecraftServer server = level.getServer();
		int delay = SotaTweaksConfig.get().companions.delaySeconds();
		List<Pending> list = new ArrayList<>(pending(server));
		list.add(new Pending(owner, output.buildResult(), server.overworld().getGameTime() + (long) delay * TICKS_PER_SECOND));
		server.overworld().setAttached(PENDING, List.copyOf(list));

		ServerPlayer player = server.getPlayerList().getPlayer(owner);
		if (player != null) {
			player.sendSystemMessage(Component.translatable("sotatweaks.companions.knocked_out",
					entity.getDisplayName(), formatDelay(delay)));
		}
		entity.discard(); // Gone without death drops, death message or experience.
		return false;
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % CHECK_INTERVAL != 0) {
			return;
		}
		List<Pending> list = pending(server);
		if (list.isEmpty()) {
			return;
		}
		long now = server.overworld().getGameTime();
		List<Pending> waiting = new ArrayList<>();
		boolean changed = false;
		for (Pending companion : list) {
			ServerPlayer owner = server.getPlayerList().getPlayer(companion.owner());
			if (companion.readyAt() > now || owner == null || owner.isSpectator() || !owner.isAlive()) {
				waiting.add(companion);
				continue;
			}
			changed = true;
			if (!bringBack(owner, companion)) {
				SotaTweaks.LOGGER.warn("Could not bring back a companion of {}, it is lost", owner.getName().getString());
			}
		}
		if (changed) {
			server.overworld().setAttached(PENDING, List.copyOf(waiting));
		}
	}

	/** Recreates the companion from its saved data next to its owner. */
	private static boolean bringBack(ServerPlayer owner, Pending companion) {
		ServerLevel level = owner.level();
		Entity entity = EntityType.loadEntityRecursive(
				TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), companion.entity()),
				level, EntitySpawnReason.LOAD, loaded -> loaded);
		if (entity == null) {
			return false;
		}
		Vec3 spot = freeSpotNear(level, owner, entity);
		entity.snapTo(spot.x, spot.y, spot.z, owner.getYRot() + 180f, 0f);
		if (!level.tryAddFreshEntityWithPassengers(entity)) {
			// Its old UUID is still in use somewhere: come back as a new entity with the same data.
			entity.setUUID(UUID.randomUUID());
			if (!level.tryAddFreshEntityWithPassengers(entity)) {
				return false;
			}
		}
		level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PLAYER_TELEPORT, SoundSource.NEUTRAL, 0.8f, 1.2f);
		owner.sendSystemMessage(Component.translatable("sotatweaks.companions.back", entity.getDisplayName()));
		return true;
	}

	/**
	 * A spot within a few blocks of the owner where the companion fits and stands on something solid,
	 * nearest first; the owner's own position if there is none.
	 */
	private static Vec3 freeSpotNear(ServerLevel level, ServerPlayer owner, Entity entity) {
		BlockPos center = owner.blockPosition();
		for (int r = 1; r <= SEARCH_RADIUS; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					for (int dy : new int[] {0, 1, -1}) {
						BlockPos pos = center.offset(dx, dy, dz);
						Vec3 spot = Vec3.atBottomCenterOf(pos);
						boolean solidBelow = !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
						if (solidBelow && level.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(spot))) {
							return spot;
						}
					}
				}
			}
		}
		return owner.position();
	}

	/** "5:00", or "a moment" for no delay. */
	public static Component formatDelay(int seconds) {
		if (seconds <= 0) {
			return Component.translatable("sotatweaks.companions.now");
		}
		return Component.literal(String.format("%d:%02d", seconds / 60, seconds % 60));
	}
}
