package io.github.sotadevop.sotatweaks.whistle;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.companions.Companions;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Whistle: lists every animal the player owns (name, where it is, a picture of it) and calls the
 * chosen one to the player, from anywhere and any dimension, sitting or not.
 *
 * <p>Animals are only in memory while their area is loaded, so the server remembers each owned
 * animal as last seen (a saved attachment on the owner, refreshed every few seconds while it is
 * loaded). To call one that is far away, its chunk is loaded for a moment until it appears.
 */
public final class Whistle {
	public static final ResourceKey<Item> KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "whistle"));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY,
			new WhistleItem(new Item.Properties().setId(KEY).stacksTo(1)));

	public static final Identifier SOUND_ID = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "item.whistle.use");
	public static final SoundEvent SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT, SOUND_ID, SoundEvent.createVariableRangeEvent(SOUND_ID));

	public static final AttachmentType<List<Pet>> PETS = AttachmentRegistry.<List<Pet>>builder()
			.persistent(Pet.CODEC.listOf())
			.copyOnDeath()
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "pets"));

	private static final int SCAN_INTERVAL = 40;
	private static final int SNAPSHOT_EVERY = 10;
	private static final int SEARCH_TICKS = 100;
	private static final int TICKS_PER_SECOND = 20;
	/** Data not needed to draw an animal, left out of the snapshot. */
	private static final List<String> NOT_DRAWN = List.of("Brain", "Items", "Inventory", "Passengers", "attributes", "Attributes",
			"active_effects", "ActiveEffects", "Leash", "leash", "Pos", "Motion");

	/** A far away animal being loaded; {@code home} is where it goes, or null for "to the player". */
	private record Search(UUID player, UUID pet, ResourceKey<net.minecraft.world.level.Level> dimension, ChunkPos chunk, boolean wasForced,
			long until, net.minecraft.core.GlobalPos home) {
	}

	private static final List<Search> SEARCHES = new ArrayList<>();
	private static int scans;

	private Whistle() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(ITEM));
		PayloadTypeRegistry.serverboundPlay().register(WhistlePayloads.RequestPets.TYPE, WhistlePayloads.RequestPets.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(WhistlePayloads.Summon.TYPE, WhistlePayloads.Summon.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(WhistlePayloads.Home.TYPE, WhistlePayloads.Home.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WhistlePayloads.Home.TYPE, (payload, context) -> home(context.player(), payload));
		PayloadTypeRegistry.clientboundPlay().register(WhistlePayloads.PetList.TYPE, WhistlePayloads.PetList.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WhistlePayloads.RequestPets.TYPE, (payload, context) -> sendList(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(WhistlePayloads.Summon.TYPE, (payload, context) -> summon(context.player(), payload.id()));
		ServerTickEvents.END_SERVER_TICK.register(Whistle::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> forget(entity));
	}

	private static boolean carries(ServerPlayer player) {
		return io.github.sotadevop.sotatweaks.backpack.Backpack.carries(player, stack -> stack.is(ITEM));
	}

	private static List<Pet> pets(ServerPlayer player) {
		List<Pet> list = player.getAttached(PETS);
		return list == null ? List.of() : list;
	}

	private static void tick(MinecraftServer server) {
		if (!SEARCHES.isEmpty()) {
			continueSearches(server);
		}
		if (server.getTickCount() % SCAN_INTERVAL != 0) {
			return;
		}
		scans++;
		scan(server, null, scans % SNAPSHOT_EVERY == 0);
	}

	/** Records every loaded owned animal of online players (or of one player). */
	private static void scan(MinecraftServer server, ServerPlayer only, boolean snapshots) {
		Map<ServerPlayer, Map<UUID, Pet>> changed = new LinkedHashMap<>();
		for (ServerLevel level : server.getAllLevels()) {
			for (Entity entity : level.getAllEntities()) {
				if (!(entity instanceof OwnableEntity) || !(entity instanceof LivingEntity living) || !living.isAlive()) {
					continue;
				}
				UUID ownerId = Companions.ownerOf(living);
				ServerPlayer owner = ownerId == null ? null : server.getPlayerList().getPlayer(ownerId);
				if (owner == null || (only != null && owner != only)) {
					continue;
				}
				Map<UUID, Pet> pets = changed.computeIfAbsent(owner, player -> {
					Map<UUID, Pet> map = new LinkedHashMap<>();
					for (Pet pet : pets(player)) {
						map.put(pet.id(), pet);
					}
					return map;
				});
				Pet old = pets.get(living.getUUID());
				CompoundTag snapshot = snapshots || old == null ? snapshot(living) : old.snapshot();
				pets.put(living.getUUID(), new Pet(living.getUUID(), BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()),
						living.hasCustomName() ? living.getCustomName().getString() : "", level.dimension(), living.blockPosition(),
						snapshot, -1, old == null ? java.util.Optional.empty() : old.home()));
			}
		}
		changed.forEach((player, pets) -> player.setAttached(PETS, List.copyOf(pets.values())));
	}

	private static CompoundTag snapshot(LivingEntity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		if (!entity.saveAsPassenger(output)) {
			return new CompoundTag();
		}
		CompoundTag tag = output.buildResult();
		NOT_DRAWN.forEach(tag::remove);
		return tag;
	}

	private static void forget(LivingEntity entity) {
		if (!(entity instanceof OwnableEntity) || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		UUID ownerId = Companions.ownerOf(entity);
		ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
		if (owner != null) {
			owner.setAttached(PETS, pets(owner).stream().filter(pet -> !pet.id().equals(entity.getUUID())).toList());
		}
	}

	/** Sends the list, with animals waiting to come back (Companions) marked with the time left. */
	private static void sendList(ServerPlayer player) {
		if (!carries(player)) {
			return;
		}
		scan(player.level().getServer(), player, true);
		Map<UUID, Integer> waiting = new LinkedHashMap<>();
		long now = player.level().getServer().overworld().getGameTime();
		for (Companions.Pending pending : Companions.pending(player.level().getServer())) {
			if (pending.owner().equals(player.getUUID())) {
				pending.entity().read("UUID", UUIDUtil.CODEC).ifPresent(id ->
						waiting.put(id, (int) Math.max(0, (pending.readyAt() - now) / TICKS_PER_SECOND)));
			}
		}
		List<Pet> list = new ArrayList<>();
		for (Pet pet : pets(player)) {
			list.add(waiting.containsKey(pet.id()) ? pet.withRespawn(waiting.get(pet.id())) : pet);
		}
		ServerPlayNetworking.send(player, new WhistlePayloads.PetList(list));
	}

	private static Pet find(ServerPlayer player, UUID id) {
		for (Pet pet : pets(player)) {
			if (pet.id().equals(id)) {
				return pet;
			}
		}
		return null;
	}

	private static void summon(ServerPlayer player, UUID id) {
		if (!SotaTweaksConfig.get().whistle.enabled || !carries(player)) {
			return;
		}
		Pet pet = find(player, id);
		if (pet == null) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SOUND, SoundSource.PLAYERS, 1.0f, 1.0f);
		for (Companions.Pending pending : Companions.pending(server)) {
			if (pending.entity().read("UUID", UUIDUtil.CODEC).map(id::equals).orElse(false)) {
				player.sendOverlayMessage(Component.translatable("sotatweaks.whistle.resting", label(pet)));
				return;
			}
		}
		fetch(player, pet, null);
	}

	/** Brings the animal to the player (home null) or to its home, loading its area first if needed. */
	private static void fetch(ServerPlayer player, Pet pet, net.minecraft.core.GlobalPos home) {
		MinecraftServer server = player.level().getServer();
		UUID id = pet.id();
		Entity entity = findLoaded(server, id);
		if (entity != null) {
			deliver(player, entity, home);
			return;
		}
		ServerLevel level = server.getLevel(pet.dimension());
		if (level == null) {
			player.sendOverlayMessage(Component.translatable("sotatweaks.whistle.lost", label(pet)));
			return;
		}
		ChunkPos chunk = new ChunkPos(pet.pos().getX() >> 4, pet.pos().getZ() >> 4);
		long packed = (chunk.x() & 0xFFFFFFFFL) | (chunk.z() & 0xFFFFFFFFL) << 32;
		boolean wasForced = level.getForceLoadedChunks().contains(packed);
		level.setChunkForced(chunk.x(), chunk.z(), true);
		SEARCHES.add(new Search(player.getUUID(), id, pet.dimension(), chunk, wasForced, server.getTickCount() + SEARCH_TICKS, home));
	}

	private static Entity findLoaded(MinecraftServer server, UUID id) {
		for (ServerLevel level : server.getAllLevels()) {
			Entity entity = level.getEntity(id);
			if (entity != null && entity.isAlive()) {
				return entity;
			}
		}
		return null;
	}

	private static void continueSearches(MinecraftServer server) {
		Iterator<Search> it = SEARCHES.iterator();
		while (it.hasNext()) {
			Search search = it.next();
			ServerLevel level = server.getLevel(search.dimension());
			Entity entity = level == null ? null : level.getEntity(search.pet());
			boolean timeout = server.getTickCount() > search.until();
			if (entity == null && !timeout) {
				continue;
			}
			it.remove();
			ServerPlayer player = server.getPlayerList().getPlayer(search.player());
			if (entity != null && player != null) {
				deliver(player, entity, search.home());
			} else if (player != null) {
				Pet pet = find(player, search.pet());
				player.sendOverlayMessage(Component.translatable("sotatweaks.whistle.lost", pet == null ? Component.empty() : label(pet)));
				player.setAttached(PETS, pets(player).stream().filter(p -> !p.id().equals(search.pet())).toList());
			}
			if (level != null && !search.wasForced()) {
				level.setChunkForced(search.chunk().x(), search.chunk().z(), false);
			}
		}
	}

	private static Component label(Pet pet) {
		return pet.name().isEmpty()
				? BuiltInRegistries.ENTITY_TYPE.getValue(pet.type()).getDescription()
				: Component.literal(pet.name());
	}

	/** Sets the home to where the player stands, or sends the animal there. */
	private static void home(ServerPlayer player, WhistlePayloads.Home payload) {
		if (!SotaTweaksConfig.get().whistle.enabled || !carries(player)) {
			return;
		}
		Pet pet = find(player, payload.id());
		if (pet == null) {
			return;
		}
		if (!payload.send()) {
			net.minecraft.core.GlobalPos home = net.minecraft.core.GlobalPos.of(player.level().dimension(), player.blockPosition());
			player.setAttached(PETS, pets(player).stream().map(p -> p.id().equals(pet.id()) ? p.withHome(home) : p).toList());
			player.sendOverlayMessage(Component.translatable("sotatweaks.whistle.home_set", label(pet)));
			sendList(player);
			return;
		}
		pet.home().ifPresent(home -> {
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SOUND, SoundSource.PLAYERS, 1.0f, 0.8f);
			fetch(player, pet, home);
		});
	}

	private static void deliver(ServerPlayer player, Entity entity, net.minecraft.core.GlobalPos home) {
		if (home == null) {
			bring(player, entity);
			return;
		}
		ServerLevel level = player.level().getServer().getLevel(home.dimension());
		if (level == null) {
			return;
		}
		entity.ejectPassengers();
		entity.stopRiding();
		if (entity instanceof Leashable leashable && leashable.isLeashed()) {
			leashable.dropLeash();
		}
		Vec3 spot = Vec3.atBottomCenterOf(home.pos());
		Entity arrived = entity.teleport(new TeleportTransition(level, spot, Vec3.ZERO, entity.getYRot(), 0f, TeleportTransition.DO_NOTHING));
		if (arrived == null) {
			return;
		}
		arrived.resetFallDistance();
		if (arrived instanceof TamableAnimal tamable) {
			tamable.setOrderedToSit(true);
			tamable.setInSittingPose(true);
		}
		level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PLAYER_TELEPORT, SoundSource.NEUTRAL, 0.6f, 1.3f);
	}

	/** Brings the animal next to the player and makes it stand up, so it follows. */
	private static void bring(ServerPlayer player, Entity entity) {
		entity.ejectPassengers();
		entity.stopRiding();
		if (entity instanceof Leashable leashable && leashable.isLeashed()) {
			leashable.dropLeash();
		}
		ServerLevel level = player.level();
		Vec3 spot = Companions.freeSpotNear(level, player, entity);
		Entity arrived = entity.teleport(new TeleportTransition(level, spot, Vec3.ZERO, player.getYRot() + 180f, 0f, TeleportTransition.DO_NOTHING));
		if (arrived == null) {
			return;
		}
		arrived.resetFallDistance();
		if (arrived instanceof TamableAnimal tamable) {
			tamable.setOrderedToSit(false);
			tamable.setInSittingPose(false);
		}
		level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PLAYER_TELEPORT, SoundSource.NEUTRAL, 0.6f, 1.3f);
	}
}
