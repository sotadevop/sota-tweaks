package io.github.sotadevop.sotatweaks.magnet;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Item magnet: items and experience orbs within range fly to the player. The speed grows with the
 * distance, so anything in range arrives in about half a second, whatever the range. Spectators and
 * dead players pull nothing; items a player dropped are left alone unless the option says so.
 */
public final class Magnet {
	/** Ticks an item takes to arrive (0.5 s). */
	private static final double ARRIVAL_TICKS = 10;
	/** Never slower than this, so the last block doesn't crawl. */
	private static final double MIN_SPEED = 0.25;

	private Magnet() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getAllLevels().forEach(Magnet::tick));
	}

	private static void tick(ServerLevel level) {
		SotaTweaksConfig.Magnet config = SotaTweaksConfig.get().magnet;
		if (!config.enabled) {
			return;
		}
		int range = config.range();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !player.isAlive()) {
				continue;
			}
			AABB area = player.getBoundingBox().inflate(range);
			Vec3 target = player.position().add(0, player.getBbHeight() / 2, 0);
			for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, item -> item.isAlive() && !item.getItem().isEmpty())) {
				if (!config.pullOwnDrops && item.getOwner() == player) {
					continue;
				}
				pull(item, target, range);
			}
			for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area, Entity::isAlive)) {
				pull(orb, target, range);
			}
		}
	}

	private static void pull(Entity entity, Vec3 target, int range) {
		Vec3 offset = target.subtract(entity.position());
		double distance = offset.length();
		if (distance < 0.5 || distance > range + 1) {
			return;
		}
		double speed = Math.max(MIN_SPEED, distance / ARRIVAL_TICKS);
		entity.setDeltaMovement(offset.scale(speed / distance));
	}
}
