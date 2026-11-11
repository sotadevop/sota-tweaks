package io.github.sotadevop.sotatweaks.warding;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Warding Stone: a block that stops hostile mobs from spawning in a box around it (natural
 * spawns, zombified piglins from nether portals, phantoms and patrols). Spawners, spawn eggs and
 * breeding are not touched. Right-click opens its screen: the box's size per axis and a camouflage
 * block it looks like. The stone and its item keep the settings.
 *
 * <p>Every level remembers its stones in a saved list (an attachment), so a stone protects its area
 * even when its own chunk is not loaded; spawn checks only compare distances against that list.
 */
public final class WardingStone {
	public static final Identifier ID = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "warding_stone");
	public static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, ID);
	public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, ID);

	public static final DataComponentType<WardSettings> SETTINGS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "warding"),
			DataComponentType.<WardSettings>builder().persistent(WardSettings.CODEC).networkSynchronized(WardSettings.STREAM_CODEC).build());

	public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY,
			new WardingStoneBlock(BlockBehaviour.Properties.of().setId(BLOCK_KEY).mapColor(MapColor.METAL)
					.strength(2.0f, 6.0f).sound(SoundType.LANTERN)));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
			new WardingStoneItem(BLOCK, new Item.Properties().setId(ITEM_KEY).useBlockDescriptionPrefix()));
	public static final BlockEntityType<WardingStoneBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
			FabricBlockEntityTypeBuilder.create(WardingStoneBlockEntity::new, BLOCK).build());

	/** The stones of a level. */
	public static final AttachmentType<List<Ward>> WARDS = AttachmentRegistry.<List<Ward>>builder()
			.persistent(Ward.CODEC.listOf())
			.initializer(List::of)
			.buildAndRegister(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "wards"));

	/** How close (blocks) a player must be to change a stone's settings. */
	private static final double REACH = 8;

	private WardingStone() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.accept(ITEM));
		PayloadTypeRegistry.clientboundPlay().register(WardingPayloads.Open.TYPE, WardingPayloads.Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(WardingPayloads.Update.TYPE, WardingPayloads.Update.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WardingPayloads.Update.TYPE,
				(payload, context) -> update(context.player(), payload.pos(), payload.settings()));
	}

	public static boolean enabled() {
		return SotaTweaksConfig.get().wardingStone.enabled;
	}

	/** Whether a block can be chosen as camouflage: a full, solid block without a block entity. */
	public static boolean validCamouflage(Identifier id) {
		Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(id);
		if (block.isEmpty() || block.get() == BLOCK || block.get() == Blocks.GRASS_BLOCK || block.get().asItem() == Items.AIR) {
			return false;
		}
		BlockState state = block.get().defaultBlockState();
		return state.isSolidRender() && !state.hasBlockEntity();
	}

	/** Opens the stone's screen for the player. */
	static void open(ServerPlayer player, BlockPos pos, WardSettings settings) {
		ServerPlayNetworking.send(player, new WardingPayloads.Open(pos, settings));
	}

	private static void update(ServerPlayer player, BlockPos pos, WardSettings settings) {
		if (!(player.level() instanceof ServerLevel level) || !level.isLoaded(pos)
				|| player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) > REACH * REACH || !player.mayBuild()
				|| !(level.getBlockEntity(pos) instanceof WardingStoneBlockEntity stone)) {
			return;
		}
		WardSettings clean = settings.clamped();
		if (clean.camouflage().isPresent() && !validCamouflage(clean.camouflage().get())) {
			clean = clean.withCamouflage(Optional.empty());
		}
		stone.setSettings(clean);
	}

	/** Remembers (or updates) the stone at {@code pos}. */
	static void track(ServerLevel level, BlockPos pos, WardSettings settings) {
		List<Ward> list = new ArrayList<>(level.getAttachedOrCreate(WARDS));
		list.removeIf(ward -> ward.pos().equals(pos));
		list.add(new Ward(pos.immutable(), settings.x(), settings.y(), settings.z()));
		level.setAttached(WARDS, List.copyOf(list));
	}

	/** Forgets the stone at {@code pos}. */
	static void untrack(ServerLevel level, BlockPos pos) {
		List<Ward> list = level.getAttachedOrCreate(WARDS);
		if (list.stream().anyMatch(ward -> ward.pos().equals(pos))) {
			level.setAttached(WARDS, list.stream().filter(ward -> !ward.pos().equals(pos)).toList());
		}
	}

	/**
	 * Whether hostile mobs must not spawn at {@code pos}. Stones whose chunk is loaded but that are
	 * gone (removed by a command or another mod) are forgotten here.
	 */
	public static boolean isWarded(ServerLevel level, BlockPos pos) {
		if (!enabled()) {
			return false;
		}
		List<Ward> list = level.getAttached(WARDS);
		if (list == null || list.isEmpty()) {
			return false;
		}
		for (Ward ward : list) {
			if (ward.covers(pos)) {
				if (level.isLoaded(ward.pos()) && !level.getBlockState(ward.pos()).is(BLOCK)) {
					untrack(level, ward.pos());
					continue;
				}
				return true;
			}
		}
		return false;
	}
}
