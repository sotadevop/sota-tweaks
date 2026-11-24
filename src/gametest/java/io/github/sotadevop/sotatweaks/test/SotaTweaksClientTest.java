package io.github.sotadevop.sotatweaks.test;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearch;
import io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearchField;
import io.github.sotadevop.sotatweaks.client.compat.LambDynLightsCompat;
import io.github.sotadevop.sotatweaks.client.config.BetaMenuOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.AppearanceOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.BackpackOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.ChestSearchOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.CompanionsOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.EquipmentSlotsOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.HungerOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.SotaTweaksScreen;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor;
import io.github.sotadevop.sotatweaks.client.enchanting.EnchantList;
import io.github.sotadevop.sotatweaks.client.enchanting.EnchantListScreen;
import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.companions.Companions;
import io.github.sotadevop.sotatweaks.client.travel.GlobeScreen;
import io.github.sotadevop.sotatweaks.client.travel.WaypointEditScreen;
import io.github.sotadevop.sotatweaks.client.whistle.WhistleScreen;
import io.github.sotadevop.sotatweaks.travel.DimensionGlobe;
import io.github.sotadevop.sotatweaks.travel.WaypointPayload;
import io.github.sotadevop.sotatweaks.whistle.Whistle;
import io.github.sotadevop.sotatweaks.whistle.WhistlePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.item.DyeColor;
import io.github.sotadevop.sotatweaks.enchanting.EnchantChoice;
import io.github.sotadevop.sotatweaks.enchanting.EnchantingTable;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import io.github.sotadevop.sotatweaks.equipment.GearVisibility;
import io.github.sotadevop.sotatweaks.client.equipment.AppearanceClient;
import io.github.sotadevop.sotatweaks.magicmirror.MagicMirror;
import io.github.sotadevop.sotatweaks.pearl.PermanentPearl;
import io.github.sotadevop.sotatweaks.torchkey.TorchKey;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Starts the real game (CI: runClientGameTest), takes screenshots of every screen the mod changes,
 * and checks keep inventory and the Magic Mirror in a real singleplayer world. A failed check throws
 * and fails the CI job. Not part of the mod jar.
 */
public class SotaTweaksClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		// The magnet would pull the items other tests drop; it gets its own test.
		SotaTweaksConfig.get().magnet.enabled = false;
		screens(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			context.waitFor(mc -> mc.level != null && mc.player != null);
			context.waitTicks(60);
			TestServerContext server = singleplayer.getServer();

			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(10);
			context.takeScreenshot("09-pause");
			context.setScreen(() -> null);

			keepInventory(context, server);
			magicMirror(context, server);
			equipmentSlots(context, server);
			torchKey(context, server);
			chestSearch(context, server);
			permanentPearl(context, server);
			companions(context, server);
			backpack(context, server);
			appearance(context, server);
			lambDynamicLights(context);
			enchanting(context, server);
			dimensionGlobe(context, server);
			whistle(context, server);
			sleep(context, server);
			worldTweaks(context, server);
			backpackSlotsOnce(context, server);
			ipnAndInventorySearch(context, server);
			permaRocket(context, server);
			magnet(context, server);
			mapWall(context, server);
			wardingStone(context, server);
			linkedGates(context, server);
			gameModeKey(context, server);
		}
		// Two more worlds: two to tick and delete, one left (an empty list opens Create World).
		for (int i = 0; i < 2; i++) {
			try (TestSingleplayerContext extra = context.worldBuilder().create()) {
				context.waitFor(mc -> mc.level != null && mc.player != null);
			}
		}
		worldMultiSelect(context);
		optionsButton(context);
	}

	/** Clicks a widget's center with the real mouse, like a player. */
	private static void clickAt(ClientGameTestContext context, double guiX, double guiY) {
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(guiX * scale, guiY * scale);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static double[] buttonCenter(ClientGameTestContext context, String label) {
		return context.computeOnClient(mc -> {
			var button = mc.gui.screen().children().stream()
					.filter(w -> w instanceof net.minecraft.client.gui.components.Button b && b.visible
							&& b.getMessage().getString().equals(label))
					.map(w -> (net.minecraft.client.gui.components.Button) w).findFirst()
					.orElseThrow(() -> new AssertionError("no visible button " + label));
			return new double[] {button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0};
		});
	}

	/** Game Mode Key: one press opens vanilla's switcher, it switches one second after the last press. */
	private static void gameModeKey(ClientGameTestContext context, TestServerContext server) {
		context.setScreen(() -> null);
		server.runOnServer(s -> player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
		context.waitTicks(5);
		context.runOnClient(mc -> {
			io.github.sotadevop.sotatweaks.client.gamemode.GameModeKey.KEY.setKey(
					com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_G, 0, 0)));
			net.minecraft.client.KeyMapping.resetMapping();
		});
		// Without cheats the key does nothing, like F3 + F4.
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "without permission the switcher must not open");
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			s.getPlayerList().op(p.nameAndId());
			s.getPlayerList().sendPlayerPermissionLevel(p);
		});
		context.waitTicks(10);
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
		context.waitTicks(5);
		String state = context.computeOnClient(mc -> "screen=" + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName())
				+ " permission=" + net.minecraft.server.commands.GameModeCommand.PERMISSION_CHECK.check(mc.player.permissions())
				+ " key=" + io.github.sotadevop.sotatweaks.client.gamemode.GameModeKey.KEY.saveString());
		check(state.startsWith("screen=GameModeSwitcherScreen"), "the game mode key should open the switcher: " + state);
		context.takeScreenshot("40-game-mode-switcher");
		context.waitTicks(30);
		check(context.computeOnClient(mc -> mc.gui.screen() == null), "the switcher should close one second after the last press");
		check(server.computeOnServer(s -> player(s).gameMode() != net.minecraft.world.level.GameType.SURVIVAL),
				"the game mode should have changed");
		server.runOnServer(s -> player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE));
		server.runOnServer(s -> s.getPlayerList().deop(player(s).nameAndId()));
		context.runOnClient(mc -> {
			io.github.sotadevop.sotatweaks.client.gamemode.GameModeKey.KEY.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
			net.minecraft.client.KeyMapping.resetMapping();
		});
	}

	/** The settings open from vanilla's Options screen, without Mod Menu. */
	private static void optionsButton(ClientGameTestContext context) {
		context.setScreen(() -> new net.minecraft.client.gui.screens.options.OptionsScreen(new TitleScreen(),
				net.minecraft.client.Minecraft.getInstance().options));
		context.waitTicks(5);
		context.takeScreenshot("03f-options-button");
		double[] at = buttonCenter(context, "Sota Tweaks...");
		clickAt(context, at[0], at[1]);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof io.github.sotadevop.sotatweaks.client.config.SotaTweaksScreen),
				"the Sota Tweaks... button in Options should open the settings");
		context.setScreen(TitleScreen::new);
	}

	/** Select mode in the world list: tick two worlds with real clicks, delete both after one confirmation. */
	private static void worldMultiSelect(ClientGameTestContext context) {
		context.setScreen(() -> new SelectWorldScreen(new TitleScreen()));
		context.waitTicks(20);
		java.util.function.Function<net.minecraft.client.Minecraft, net.minecraft.client.gui.screens.worldselection.WorldSelectionList> listOf =
				mc -> (net.minecraft.client.gui.screens.worldselection.WorldSelectionList) mc.gui.screen().children().stream()
						.filter(w -> w instanceof net.minecraft.client.gui.screens.worldselection.WorldSelectionList).findFirst().orElseThrow();
		int before = context.computeOnClient(mc -> io.github.sotadevop.sotatweaks.client.worldselect.MultiSelect.visible(listOf.apply(mc)).size());
		check(before >= 3, "the world list should show at least three worlds, was " + before);

		double[] select = buttonCenter(context, "Select");
		clickAt(context, select[0], select[1]);
		check(context.computeOnClient(mc -> ((io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost) mc.gui.screen())
				.sotatweaks$multiSelect().active()), "the Select button should turn select mode on");
		context.takeScreenshot("03b-world-select-mode");

		for (int row = 0; row < 2; row++) {
			int index = row;
			double[] at = context.computeOnClient(mc -> {
				var entry = listOf.apply(mc).children().get(index);
				return new double[] {entry.getContentXMiddle(), entry.getContentYMiddle()};
			});
			clickAt(context, at[0], at[1]);
		}
		context.takeScreenshot("03c-world-select-ticked");
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof SelectWorldScreen), "ticking must not join a world");
		// The Delete key only opens the confirmation; Cancel keeps both worlds and select mode.
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_DELETE);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen),
				"the Delete key should open the confirmation");
		double[] cancel = buttonCenter(context, "Cancel");
		clickAt(context, cancel[0], cancel[1]);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof SelectWorldScreen
				&& io.github.sotadevop.sotatweaks.client.worldselect.MultiSelect.visible(listOf.apply(mc)).size() == before
				&& ((io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost) mc.gui.screen()).sotatweaks$multiSelect().active()),
				"Cancel after the Delete key must keep the worlds and select mode");
		double[] delete = buttonCenter(context, "Delete (2)");
		clickAt(context, delete[0], delete[1]);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen),
				"Delete (2) should ask first");
		context.takeScreenshot("03d-world-select-confirm");

		double[] yes = buttonCenter(context, "Delete");
		clickAt(context, yes[0], yes[1]);
		context.waitFor(mc -> mc.gui.screen() instanceof SelectWorldScreen
				&& io.github.sotadevop.sotatweaks.client.worldselect.MultiSelect.visible(listOf.apply(mc)).size() == before - 2);
		check(!context.computeOnClient(mc -> ((io.github.sotadevop.sotatweaks.client.worldselect.MultiSelectHost) mc.gui.screen())
				.sotatweaks$multiSelect().active()), "select mode should end after deleting");
		context.takeScreenshot("03e-world-select-after");
		context.setScreen(TitleScreen::new);
	}

	/** Map wall: a 2x2 wall of frames gets four filled maps, and building it again costs nothing. */
	private static void mapWall(ClientGameTestContext context, TestServerContext server) {
		int frameId = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			var level = s.overworld();
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(Items.MAP, 4));
			int id = 0;
			for (int dx = 0; dx < 2; dx++) {
				for (int dy = 0; dy < 2; dy++) {
					net.minecraft.core.BlockPos wall = new net.minecraft.core.BlockPos(30 + dx, 100 + dy, 30);
					level.setBlockAndUpdate(wall, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
					net.minecraft.world.entity.decoration.ItemFrame frame = new net.minecraft.world.entity.decoration.ItemFrame(
							level, wall.south(), net.minecraft.core.Direction.SOUTH);
					level.addFreshEntity(frame);
					id = frame.getId();
				}
			}
			p.teleportTo(30.5, 100, 33.5);
			return id;
		});
		context.waitTicks(5);
		server.runOnServer(s -> io.github.sotadevop.sotatweaks.mapwall.MapWall.build(player(s), frameId, 0, 0, 0));
		context.waitTicks(5);
		long filled = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,
				new net.minecraft.world.phys.AABB(28, 98, 28, 34, 104, 33), f -> f.getItem().is(Items.FILLED_MAP)).size());
		check(filled == 4, "the map wall should put a filled map into each of the 4 frames, got " + filled);
		check(server.computeOnServer(s -> player(s).getInventory().countItem(Items.MAP) == 0), "the wall should take the 4 empty maps");
		server.runCommand("tp @a 31 100 33.5 180 0");
		context.waitTicks(20);
		context.takeScreenshot("50-map-wall");
		context.setScreen(() -> new io.github.sotadevop.sotatweaks.client.mapwall.MapWallScreen(
				new io.github.sotadevop.sotatweaks.mapwall.MapWallPayloads.Open(frameId, 2, 2, 0, 0, 0, true, 2, 1, 31, 33,
						new io.github.sotadevop.sotatweaks.mapwall.MapWallPayloads.Maps3D(true, true, 40, -64, 320))));
		context.waitTicks(5);
		context.takeScreenshot("51-map-wall-screen");
		context.setScreen(() -> null);
		server.runOnServer(s -> io.github.sotadevop.sotatweaks.mapwall.MapWall.build(player(s), frameId, 1, 0, 0));
		context.waitTicks(3);
		check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class,
				new net.minecraft.world.phys.AABB(28, 98, 28, 34, 104, 33), f -> f.getItem().is(Items.FILLED_MAP)).size()) == 4,
				"moving the area should replace the maps for free");
	}

	/**
	 * Warding Stone: the level's list follows placing, settings and breaking; the camouflage shows
	 * (with its rune); the screen, the block list and the outline while holding one.
	 */
	private static void wardingStone(ClientGameTestContext context, TestServerContext server) {
		net.minecraft.core.BlockPos stone = new net.minecraft.core.BlockPos(60, 100, 60);
		net.minecraft.resources.Identifier planks = net.minecraft.resources.Identifier.withDefaultNamespace("oak_planks");
		server.runOnServer(s -> {
			var level = s.overworld();
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -1; dz <= 4; dz++) {
					level.setBlockAndUpdate(stone.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
				}
			}
			level.setBlockAndUpdate(stone.west(), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
			level.setBlockAndUpdate(stone, io.github.sotadevop.sotatweaks.warding.WardingStone.BLOCK.defaultBlockState());
		});
		check(server.computeOnServer(s -> io.github.sotadevop.sotatweaks.warding.WardingStone.isWarded(s.overworld(), stone.east(16))),
				"a new Warding Stone should protect 16 blocks to the east");
		check(!server.computeOnServer(s -> io.github.sotadevop.sotatweaks.warding.WardingStone.isWarded(s.overworld(), stone.east(17))),
				"17 blocks to the east is outside the default box");
		check(!server.computeOnServer(s -> io.github.sotadevop.sotatweaks.warding.WardingStone.isWarded(s.overworld(), stone.above(9))),
				"9 blocks up is outside the default box (8)");
		server.runOnServer(s -> ((io.github.sotadevop.sotatweaks.warding.WardingStoneBlockEntity) s.overworld().getBlockEntity(stone))
				.setSettings(new io.github.sotadevop.sotatweaks.warding.WardSettings(4, 30, 4, java.util.Optional.of(planks))));
		check(!server.computeOnServer(s -> io.github.sotadevop.sotatweaks.warding.WardingStone.isWarded(s.overworld(), stone.east(16))),
				"after shrinking to 4, 16 blocks east should not be protected");
		check(server.computeOnServer(s -> io.github.sotadevop.sotatweaks.warding.WardingStone.isWarded(s.overworld(), stone.above(30))),
				"after growing Y to 30, 30 blocks up should be protected");

		server.runCommand("tp @a 60.5 100 63.5 180 35");
		context.waitTicks(20);
		context.takeScreenshot("52-warding-camouflage");
		context.setScreen(() -> new io.github.sotadevop.sotatweaks.client.warding.WardingScreen(stone,
				new io.github.sotadevop.sotatweaks.warding.WardSettings(4, 2, 3, java.util.Optional.of(planks))));
		context.waitTicks(5);
		context.takeScreenshot("53-warding-screen");
		context.setScreen(() -> new io.github.sotadevop.sotatweaks.client.warding.CamouflageScreen(
				new io.github.sotadevop.sotatweaks.client.warding.WardingScreen(stone,
						new io.github.sotadevop.sotatweaks.warding.WardSettings(4, 2, 3, java.util.Optional.of(planks)))));
		context.waitTicks(5);
		context.takeScreenshot("54-warding-camouflage-list");
		context.setScreen(() -> null);
		server.runOnServer(s -> {
			// The screen sent its settings when it was replaced; put the test's back.
			((io.github.sotadevop.sotatweaks.warding.WardingStoneBlockEntity) s.overworld().getBlockEntity(stone))
					.setSettings(new io.github.sotadevop.sotatweaks.warding.WardSettings(4, 2, 3, java.util.Optional.of(planks)));
			player(s).getInventory().clearContent();
			player(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
					new ItemStack(io.github.sotadevop.sotatweaks.warding.WardingStone.ITEM));
		});
		context.waitTicks(25);
		context.takeScreenshot("55-warding-outline");

		// The loot table's drop, computed directly (the test world may have block drops turned off).
		String drops = server.computeOnServer(s -> net.minecraft.world.level.block.Block.getDrops(s.overworld().getBlockState(stone),
						s.overworld(), stone, s.overworld().getBlockEntity(stone)).stream()
				.map(stack -> stack.getItem() + "=" + stack.get(io.github.sotadevop.sotatweaks.warding.WardingStone.SETTINGS))
				.toList().toString());
		check(drops.contains("warding_stone") && drops.contains("minecraft:oak_planks"),
				"the dropped Warding Stone should keep its settings, drops: " + drops);
		server.runOnServer(s -> {
			player(s).getInventory().clearContent();
			s.overworld().destroyBlock(stone, false);
		});
		context.waitTicks(3);
		check(!server.computeOnServer(s -> io.github.sotadevop.sotatweaks.warding.WardingStone.isWarded(s.overworld(), stone)),
				"a broken Warding Stone should protect nothing");
		server.runCommand("kill @e[type=item]");
	}

	/** Item magnet: an item 6 blocks away flies to the player; with the magnet off it stays. */
	/** Seamless gate rows: a closed row of 3 gates (no posts between them) next to a single gate, then open. */
	private static void linkedGates(ClientGameTestContext context, TestServerContext server) {
		net.minecraft.core.BlockPos base = new net.minecraft.core.BlockPos(80, 100, 80);
		net.minecraft.world.level.block.state.BlockState gate = net.minecraft.world.level.block.Blocks.OAK_FENCE_GATE.defaultBlockState()
				.setValue(net.minecraft.world.level.block.FenceGateBlock.FACING, net.minecraft.core.Direction.NORTH);
		server.runOnServer(s -> {
			var level = s.overworld();
			for (int dx = -3; dx <= 4; dx++) {
				for (int dz = -1; dz <= 4; dz++) {
					level.setBlockAndUpdate(base.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
				}
			}
			for (int dx = -2; dx <= 0; dx++) {
				level.setBlockAndUpdate(base.offset(dx, 0, 0), gate);
			}
			level.setBlockAndUpdate(base.offset(2, 0, 0), gate);
		});
		server.runCommand("tp @a 80.5 100.5 83.5 180 20");
		context.waitTicks(30);
		context.takeScreenshot("56-linked-gates-closed");
		server.runOnServer(s -> {
			for (int dx = -2; dx <= 0; dx++) {
				s.overworld().setBlockAndUpdate(base.offset(dx, 0, 0), gate.setValue(net.minecraft.world.level.block.FenceGateBlock.OPEN, true));
			}
		});
		context.waitTicks(10);
		context.takeScreenshot("57-linked-gates-open");
	}

	private static void magnet(ClientGameTestContext context, TestServerContext server) {
		java.util.function.Function<MinecraftServer, Integer> spawn = s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(s.overworld(),
					p.getX() + 6, p.getY() + 0.5, p.getZ(), new ItemStack(Items.EMERALD, 3), 0, 0, 0);
			s.overworld().addFreshEntity(item);
			return item.getId();
		};
		server.runOnServer(s -> SotaTweaksConfig.get().magnet.enabled = false);
		server.computeOnServer(spawn::apply);
		context.waitTicks(40);
		check(server.computeOnServer(s -> player(s).getInventory().countItem(Items.EMERALD) == 0), "with the magnet off the item should stay");
		server.runOnServer(s -> {
			SotaTweaksConfig.get().magnet.enabled = true;
			SotaTweaksConfig.get().magnet.strength = 2;
		});
		context.waitTicks(40);
		int emeralds = server.computeOnServer(s -> player(s).getInventory().countItem(Items.EMERALD));
		server.runOnServer(s -> {
			SotaTweaksConfig.get().magnet.enabled = false;
			player(s).getInventory().clearContent();
		});
		check(emeralds == 3, "the magnet should pull the emeralds 6 blocks away into the inventory, got " + emeralds);
	}

	/** Perma Rocket: on the ground with an elytra on, right-click launches you up; it is never used up. */
	private static void permaRocket(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
			p.getInventory().setSelectedSlot(0);
			p.getInventory().setItem(0, new ItemStack(io.github.sotadevop.sotatweaks.rocket.PermaRocket.ITEM));
		});
		context.waitTicks(10);
		double startY = context.computeOnClient(mc -> mc.player.getY());
		context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
		context.waitTicks(8);
		double peak = context.computeOnClient(mc -> mc.player.getY());
		context.takeScreenshot("45-perma-rocket-launch");
		check(peak - startY > 4, "the Perma Rocket should launch the player up, rose " + (peak - startY));
		check(server.computeOnServer(s -> player(s).getInventory().getItem(0).is(io.github.sotadevop.sotatweaks.rocket.PermaRocket.ITEM)),
				"the Perma Rocket should not be used up");
		context.waitTicks(60);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			p.getInventory().setItem(0, ItemStack.EMPTY);
		});
	}

	/** Every menu with the player's inventory gets the 27 backpack slots exactly once. */
	private static void backpackSlotsOnce(ClientGameTestContext context, TestServerContext server) {
		String doubled = server.computeOnServer(s -> {
			var inventory = player(s).getInventory();
			List<net.minecraft.world.inventory.AbstractContainerMenu> menus = List.of(
					new net.minecraft.world.inventory.FurnaceMenu(0, inventory),
					new net.minecraft.world.inventory.BlastFurnaceMenu(0, inventory),
					new net.minecraft.world.inventory.SmokerMenu(0, inventory),
					new net.minecraft.world.inventory.AnvilMenu(0, inventory),
					new net.minecraft.world.inventory.SmithingMenu(0, inventory),
					new net.minecraft.world.inventory.CraftingMenu(0, inventory),
					new net.minecraft.world.inventory.ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x3, 0, inventory,
							new net.minecraft.world.SimpleContainer(27), 3));
			StringBuilder wrong = new StringBuilder();
			for (var menu : menus) {
				long count = menu.slots.stream().filter(slot -> slot instanceof BackpackSlot).count();
				if (count != 27) {
					wrong.append(menu.getClass().getSimpleName()).append(": ").append(count).append(' ');
				}
			}
			return wrong.toString();
		});
		check(doubled.isEmpty(), "each menu should have 27 backpack slots, got " + doubled);
		// A carved pumpkin in the backpack unlocks the headgear slot.
		boolean unlocked = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			Boolean before = p.getAttached(ExtraSlot.HEADGEAR.unlocked);
			ItemStack wornBefore = ExtraSlot.BACKPACK.get(p);
			p.removeAttached(ExtraSlot.HEADGEAR.unlocked);
			ItemStack pack = new ItemStack(Backpack.ITEM);
			pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.CARVED_PUMPKIN))));
			ExtraSlot.BACKPACK.set(p, pack);
			io.github.sotadevop.sotatweaks.equipment.ExtraSlots.checkUnlocks(p);
			boolean result = Boolean.TRUE.equals(p.getAttached(ExtraSlot.HEADGEAR.unlocked));
			ExtraSlot.BACKPACK.set(p, wornBefore);
			if (before != null) {
				p.setAttached(ExtraSlot.HEADGEAR.unlocked, before);
			}
			return result;
		});
		check(unlocked, "a carved pumpkin in the backpack should unlock the headgear slot");
		// Inventory screen: the backpack works like the main rows (apples to the hotbar, a helmet onto
		// the head), and the hotbar overflows into the backpack when the main rows are full.
		String inventoryMoves = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			List<ItemStack> saved = new ArrayList<>();
			for (int i = 0; i < 41; i++) {
				saved.add(p.getInventory().getItem(i));
				p.getInventory().setItem(i, ItemStack.EMPTY);
			}
			ItemStack wornBefore = ExtraSlot.BACKPACK.get(p);
			ItemStack pack = new ItemStack(Backpack.ITEM);
			pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.APPLE, 10),
					new ItemStack(Items.IRON_HELMET))));
			ExtraSlot.BACKPACK.set(p, pack);
			var menu = p.inventoryMenu;
			StringBuilder wrong = new StringBuilder();
			int apples = -1;
			int helmet = -1;
			for (int i = 0; i < menu.slots.size(); i++) {
				if (menu.slots.get(i) instanceof BackpackSlot slot && slot.getItem().is(Items.APPLE)) {
					apples = i;
				}
				if (menu.slots.get(i) instanceof BackpackSlot slot && slot.getItem().is(Items.IRON_HELMET)) {
					helmet = i;
				}
			}
			menu.quickMoveStack(p, apples);
			if (!p.getInventory().getItem(0).is(Items.APPLE)) {
				wrong.append("apples not in the hotbar; ");
			}
			menu.quickMoveStack(p, helmet);
			if (!p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.IRON_HELMET)) {
				wrong.append("helmet not worn; ");
			}
			for (int i = 9; i < 36; i++) {
				p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
			}
			menu.quickMoveStack(p, 36); // hotbar slot 0: the apples
			if (backpackCount(ExtraSlot.BACKPACK.get(p), Items.APPLE) != 10) {
				wrong.append("hotbar apples not in the backpack with full main rows; ");
			}
			ExtraSlot.BACKPACK.set(p, wornBefore);
			p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
			for (int i = 0; i < 41; i++) {
				p.getInventory().setItem(i, saved.get(i));
			}
			return wrong.toString();
		});
		check(inventoryMoves.isEmpty(), "shift-click in the inventory with the backpack: " + inventoryMoves);
		// Furnace output with a full inventory goes into the backpack on shift-click.
		int[] furnace = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			List<ItemStack> saved = new ArrayList<>();
			for (int i = 0; i < 36; i++) {
				saved.add(p.getInventory().getItem(i));
				p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
			}
			ItemStack wornBefore = ExtraSlot.BACKPACK.get(p);
			ExtraSlot.BACKPACK.set(p, new ItemStack(Backpack.ITEM));
			var menu = new net.minecraft.world.inventory.FurnaceMenu(0, p.getInventory());
			menu.getSlot(2).set(new ItemStack(Items.COOKED_BEEF, 10));
			menu.quickMoveStack(p, 2);
			int left = menu.getSlot(2).getItem().getCount();
			int inBackpack = backpackCount(ExtraSlot.BACKPACK.get(p), Items.COOKED_BEEF);
			ExtraSlot.BACKPACK.set(p, wornBefore);
			for (int i = 0; i < 36; i++) {
				p.getInventory().setItem(i, saved.get(i));
			}
			return new int[] {left, inBackpack};
		});
		check(furnace[0] == 0 && furnace[1] == 10, "furnace output should go into the backpack when the inventory is full, left "
				+ furnace[0] + ", in backpack " + furnace[1]);
	}

	/** Auto-replant, the anvil's cost cap and instant villager restock. */
	private static void worldTweaks(ClientGameTestContext context, TestServerContext server) {
		BlockPos base = server.computeOnServer(s -> player(s).blockPosition().offset(4, 0, 4));
		BlockPos spot = base.offset(3, 0, 0);
		server.runOnServer(s -> {
			Level level = s.overworld();
			SotaTweaksConfig.get().replant.delay = 1;
			level.setBlockAndUpdate(spot.below(), Blocks.GRASS_BLOCK.defaultBlockState());
			level.setBlockAndUpdate(spot, Blocks.AIR.defaultBlockState());
			level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, spot.getX() + 0.5, spot.getY() + 0.3,
					spot.getZ() + 0.5, new ItemStack(Items.OAK_SAPLING, 2), 0, 0, 0));
		});
		context.waitTicks(60);
		String replant = server.computeOnServer(s -> {
			var level = s.overworld();
			// The item can roll to a neighbouring block before it plants, so the 3 x 3 around the spot counts.
			if (BlockPos.betweenClosedStream(spot.offset(-1, 0, -1), spot.offset(1, 0, 1))
					.anyMatch(pos -> level.getBlockState(pos).is(Blocks.OAK_SAPLING))) {
				return "";
			}
			return level.getBlockState(spot) + " on " + level.getBlockState(spot.below()) + ", items: "
					+ level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(3))
					.stream().map(e -> e.getItem() + " age " + e.getAge() + " ground " + e.onGround() + " at " + e.blockPosition()).toList();
		});
		check(replant.isEmpty(), "a sapling lying on grass should plant itself: " + replant);
		server.runOnServer(s -> SotaTweaksConfig.get().replant.delay = 5);

		int[] anvil = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			var menu = new net.minecraft.world.inventory.AnvilMenu(0, p.getInventory(),
					net.minecraft.world.inventory.ContainerLevelAccess.create(s.overworld(), base));
			ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
			sword.set(DataComponents.REPAIR_COST, 60);
			ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
			book.enchant(s.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
					.getOrThrow(Enchantments.SHARPNESS), 3);
			menu.getSlot(0).set(sword);
			menu.getSlot(1).set(book);
			menu.createResult();
			int capped = menu.getCost();
			boolean result = menu.getSlot(2).hasItem();
			SotaTweaksConfig.get().anvil.enabled = false;
			menu.createResult();
			int vanilla = menu.getCost();
			boolean vanillaResult = menu.getSlot(2).hasItem();
			SotaTweaksConfig.get().anvil.enabled = true;
			return new int[] {capped, result ? 1 : 0, vanilla, vanillaResult ? 1 : 0};
		});
		check(anvil[0] == 39 && anvil[1] == 1, "an expensive anvil job should cost 39 and give a result, was " + anvil[0]);
		check(anvil[2] >= 40, "with the tweak off, the same job should be too expensive, was " + anvil[2]);
	}

	private static void screens(ClientGameTestContext context) {
		context.waitForScreen(TitleScreen.class);
		context.waitTicks(20);
		context.takeScreenshot("01-title");

		context.setScreen(() -> new OptionsScreen(new TitleScreen(), context.computeOnClient(mc -> mc.options)));
		context.waitTicks(5);
		context.takeScreenshot("02-options");

		context.setScreen(() -> new SelectWorldScreen(new TitleScreen()));
		context.waitTicks(10);
		context.takeScreenshot("03-world-select");

		for (int i = 0; i < SotaTweaksScreen.categories(); i++) {
			SotaTweaksScreen.select(i);
			context.setScreen(() -> new SotaTweaksScreen(new TitleScreen()));
			context.waitTicks(5);
			context.takeScreenshot("04-settings-tab" + i);
		}
		SotaTweaksScreen.select(0);
		// The torch key button: click it, press K, the torch key is K.
		context.setScreen(() -> new SotaTweaksScreen(new TitleScreen()));
		context.waitTicks(5);
		double[] keyButton = context.computeOnClient(mc -> {
			var button = mc.gui.screen().children().stream()
					.filter(w -> w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("Not set"))
					.map(w -> (net.minecraft.client.gui.components.Button) w).findFirst().orElseThrow();
			double scale = mc.getWindow().getGuiScale();
			return new double[] {(button.getX() + button.getWidth() / 2.0) * scale, (button.getY() + 10) * scale};
		});
		context.getInput().setCursorPos(keyButton[0], keyButton[1]);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		context.takeScreenshot("04b-settings-torch-key-listening");
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_K);
		context.waitTicks(2);
		context.takeScreenshot("04c-settings-torch-key-set");
		check(context.computeOnClient(mc -> io.github.sotadevop.sotatweaks.client.torchkey.TorchKeyClient.PLACE_TORCH.saveString()
				.equals("key.keyboard.k")), "the torch key button should set the torch key");
		context.runOnClient(mc -> {
			io.github.sotadevop.sotatweaks.client.torchkey.TorchKeyClient.PLACE_TORCH.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
			net.minecraft.client.KeyMapping.resetMapping();
		});
		context.setScreen(() -> new io.github.sotadevop.sotatweaks.client.config.ReplantOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06h-settings-replant");

		context.setScreen(() -> new BetaMenuOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("05-settings-beta-menu");

		context.setScreen(() -> new HungerOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06-settings-hunger");

		context.setScreen(() -> new EquipmentSlotsOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06b-settings-equipment-slots");

		context.setScreen(() -> new CompanionsOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06d-settings-companions");

		context.setScreen(() -> new BackpackOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06e-settings-backpack");

		context.setScreen(() -> new AppearanceOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06f-settings-appearance");

		context.setScreen(() -> new ChestSearchOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06c-settings-chest-search");

		// Beta Menu switched off: the vanilla title screen must come back.
		context.runOnClient(mc -> SotaTweaksConfig.get().betaMenu.enabled = false);
		context.setScreen(TitleScreen::new);
		context.waitTicks(10);
		context.takeScreenshot("07-title-beta-menu-off");
		context.runOnClient(mc -> SotaTweaksConfig.get().betaMenu.enabled = true);

		context.setScreen(TitleScreen::new);
		context.waitTicks(5);
		if (context.tryClickScreenButton("modmenu.title")) {
			context.waitTicks(10);
			context.takeScreenshot("08-modmenu");
		}
		context.setScreen(TitleScreen::new);
		context.waitTicks(5);
	}

	/** Dies with items and checks they are still there after respawning, while the game rule stays off. */
	private static void keepInventory(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("give @a sotatweaks:magic_mirror");
		server.runCommand("give @a minecraft:diamond 7");
		context.waitTicks(10);
		context.takeScreenshot("10-mirror-in-hand");

		boolean rule = server.computeOnServer(s -> s.overworld().getGameRules().get(GameRules.KEEP_INVENTORY));
		check(!rule, "the world's keep_inventory game rule should stay false; the mod must not change it");

		server.runCommand("kill @a");
		context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying());
		context.waitTicks(20);
		context.takeScreenshot("11-death");
		context.runOnClient(mc -> mc.player.respawn());
		server.waitFor(s -> !s.getPlayerList().getPlayers().isEmpty() && player(s).isAlive());
		context.waitFor(mc -> mc.player != null && mc.player.isAlive());
		context.setScreen(() -> null);
		context.waitTicks(20);

		int diamonds = server.computeOnServer(s -> player(s).getInventory().countItem(Items.DIAMOND));
		int mirrors = server.computeOnServer(s -> player(s).getInventory().countItem(MagicMirror.ITEM));
		check(diamonds == 7, "diamonds after death: " + diamonds);
		check(mirrors == 1, "mirrors after death: " + mirrors);
	}

	/** Uses the mirror far away in the Overworld, from the Nether, and while switched off. */
	private static void magicMirror(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("tp @a 400 120 400");
		context.waitTicks(20);
		useMirror(server);
		context.waitTicks(20);
		check(server.computeOnServer(s -> inOverworld(player(s)) && distanceFrom400(player(s)) > 100),
				"mirror should bring the player from 400/400 back to world spawn");

		server.runCommand("execute in minecraft:the_nether run tp @a 0 100 0");
		server.waitFor(s -> player(s).level().dimension().equals(Level.NETHER));
		context.waitTicks(40);
		useMirror(server);
		server.waitFor(s -> inOverworld(player(s)));
		context.waitTicks(40);
		context.takeScreenshot("12-home-from-nether");

		SotaTweaksConfig.get().magicMirror.enabled = false;
		try {
			server.runCommand("tp @a 400 120 400");
			context.waitTicks(20);
			useMirror(server);
			context.waitTicks(20);
			check(server.computeOnServer(s -> distanceFrom400(player(s)) < 2),
					"switched-off mirror should not teleport");
		} finally {
			SotaTweaksConfig.get().magicMirror.enabled = true;
		}
	}

	/**
	 * Equipment Slots: puts an elytra and a turtle shell in by right-click while wearing a helmet and
	 * a chestplate, and a totem by command; checks the layout, screenshots the inventory, then
	 * checks each slot's effect (gliding and wear, water breathing, mob head, pumpkin, totem) and
	 * the death drops.
	 */
	private static void equipmentSlots(ClientGameTestContext context, TestServerContext server) {
		// The mirror test leaves the player high in the air; the mirror brings them safely to spawn.
		useMirror(server);
		context.waitTicks(20);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
		});
		context.waitTicks(20);
		// The slots start locked; nothing has unlocked them yet.
		for (ExtraSlot slot : ExtraSlot.values()) {
			check(!server.computeOnServer(s -> slot.isUnlocked(player(s))), slot + " slot should start locked");
		}
		check(context.computeOnClient(mc -> EquipmentSlotsClient.shownSlots(mc.player.inventoryMenu).isEmpty()),
				"locked slots should not show in the inventory");
		// Picking up a fitting item unlocks a slot.
		server.runCommand("give @a minecraft:elytra");
		server.runCommand("give @a minecraft:turtle_helmet");
		server.runCommand("give @a minecraft:totem_of_undying");
		server.runCommand("give @a minecraft:torch");
		server.runCommand("give @a sotatweaks:backpack");
		context.waitTicks(25);
		for (ExtraSlot slot : ExtraSlot.values()) {
			check(server.computeOnServer(s -> slot.isUnlocked(player(s))), slot + " slot should unlock after picking up an item for it");
		}
		check(context.computeOnClient(mc -> ExtraSlot.TOTEM.isUnlocked(mc.player)), "the client should learn that the slots are unlocked");
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent(); // Also clears the armor in 26.3, so it is put back.
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ELYTRA));
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TURTLE_HELMET));
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
			ExtraSlot.TOTEM.set(p, new ItemStack(Items.TOTEM_OF_UNDYING));
			ExtraSlot.LIGHT.set(p, new ItemStack(Items.LANTERN));
			ExtraSlot.BACKPACK.set(p, new ItemStack(Backpack.ITEM));
		});
		context.waitTicks(10);
		check(server.computeOnServer(s -> ExtraSlot.LIGHT.fits(new ItemStack(Items.SOUL_LANTERN)) && ExtraSlot.LIGHT.fits(new ItemStack(Items.TORCH))
				&& !ExtraSlot.LIGHT.fits(new ItemStack(Items.GLOWSTONE))), "the light slot should take torches and lanterns only");
		check(server.computeOnServer(s -> ExtraSlot.ELYTRA.get(player(s)).is(Items.ELYTRA)), "right-click should put the elytra into the elytra slot");
		check(server.computeOnServer(s -> ExtraSlot.HEADGEAR.get(player(s)).is(Items.TURTLE_HELMET)), "right-click should put the turtle shell into the headgear slot");
		check(server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)), "the chestplate should stay on");
		check(server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)), "the helmet should stay on");
		check(server.computeOnServer(s -> player(s).getMainHandItem().isEmpty()), "the items should leave the hand");
		check(context.computeOnClient(mc -> ExtraSlot.ELYTRA.get(mc.player).is(Items.ELYTRA)), "the client should receive the elytra slot");

		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.takeScreenshot("13-inventory-equipment-slots");
		// Five slots don't fit above the offhand, so they form the row above the armor.
		checkLayout(context, false);
		context.setScreen(() -> null);

		// The backpack with the pack: the strip on the right, then the rows below (GUI scale 1 for room).
		server.runOnServer(s -> ExtraSlot.BACKPACK.set(player(s), new ItemStack(Backpack.ITEM)));
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("17c-backpack-right-resource-pack");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(1);
			mc.resizeGui();
		});
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("17d-backpack-below-resource-pack");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(0);
			mc.resizeGui();
		});
		context.setScreen(() -> null);
		server.runOnServer(s -> ExtraSlot.BACKPACK.set(player(s), ItemStack.EMPTY));
		context.waitTicks(5);
		// A switched-off slot still shows while it holds something, so empty them first.
		server.runOnServer(s -> {
			ExtraSlot.LIGHT.set(player(s), ItemStack.EMPTY);
			ExtraSlot.BACKPACK.set(player(s), ItemStack.EMPTY);
		});
		SotaTweaksConfig.get().equipmentSlots.light = false;
		SotaTweaksConfig.get().backpack.enabled = false;
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.takeScreenshot("13b-inventory-three-slots");
		checkLayout(context, true);
		context.setScreen(() -> null);
		SotaTweaksConfig.get().equipmentSlots.light = true;
		SotaTweaksConfig.get().backpack.enabled = true;
		server.runOnServer(s -> {
			ExtraSlot.LIGHT.set(player(s), new ItemStack(Items.LANTERN));
			ExtraSlot.BACKPACK.set(player(s), new ItemStack(Backpack.ITEM));
		});
		context.waitTicks(5);
		server.runCommand("gamemode creative @a");
		context.waitTicks(10);
		openCreativeInventoryTabNextTime();
		context.setScreen(() -> new CreativeModeInventoryScreen(Minecraft.getInstance().player,
				Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(10);
		context.takeScreenshot("14-creative-equipment-slots");
		// Backpack in creative: three rows between the main rows and the hotbar (like survival), the
		// hotbar below them, and a change there reaches the server's backpack (creative slot packet).
		String creativeSlots = context.computeOnClient(mc -> {
			var menu = ((CreativeModeInventoryScreen) mc.gui.screen()).getMenu();
			StringBuilder out = new StringBuilder();
			for (var slot : menu.slots) {
				out.append(slot.getClass().getSimpleName()).append('/').append(slot.container.getClass().getSimpleName()).append('#')
						.append(slot.getContainerSlot()).append('@').append(slot.x).append(',').append(slot.y).append(' ');
			}
			return out.toString();
		});
		check(context.computeOnClient(mc -> {
			var menu = ((CreativeModeInventoryScreen) mc.gui.screen()).getMenu();
			long rows = menu.slots.stream().filter(slot -> slot.container instanceof io.github.sotadevop.sotatweaks.backpack.BackpackContainer
					&& slot.x >= 9 && slot.x <= 9 + 8 * 18 && slot.y >= 108 && slot.y <= 144).count();
			long hotbar = menu.slots.stream().filter(slot -> slot.container instanceof net.minecraft.world.entity.player.Inventory
					&& slot.y == 166).count();
			return rows == Backpack.SIZE && hotbar == 9;
		}), "creative: backpack rows between the main rows and the hotbar, hotbar at the bottom: " + creativeSlots);
		context.runOnClient(mc -> {
			var inventoryMenu = mc.player.inventoryMenu;
			for (int i = 0; i < inventoryMenu.slots.size(); i++) {
				if (inventoryMenu.slots.get(i) instanceof BackpackSlot) {
					inventoryMenu.slots.get(i).set(new ItemStack(Items.APPLE, 5));
					mc.gameMode.handleCreativeModeItemAdd(new ItemStack(Items.APPLE, 5), i);
					break;
				}
			}
		});
		context.waitTicks(5);
		check(server.computeOnServer(s -> backpackCount(ExtraSlot.BACKPACK.get(player(s)), Items.APPLE)) == 5,
				"creative: an item put into the backpack must reach the server");
		context.setScreen(() -> null);
		server.runCommand("gamemode survival @a");

		withResourcePack(context, server);

		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("15-headgear-and-wings");
		check(server.computeOnServer(s -> player(s).hasEffect(MobEffects.WATER_BREATHING)),
				"the turtle shell in the headgear slot should give water breathing");

		// Elytra minimum height: 2 blocks above a block the elytra stays closed (default needs 3).
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(new net.minecraft.core.BlockPos(0, 200, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
		server.runCommand("tp @a 0.5 203 0.5");
		context.waitTicks(1);
		check(!server.computeOnServer(s -> player(s).tryToStartFallFlying()), "2 blocks above the ground the elytra should stay closed");
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(new net.minecraft.core.BlockPos(0, 200, 0), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
		server.runCommand("tp @a 0 220 0");
		context.waitTicks(8);
		check(server.computeOnServer(s -> player(s).tryToStartFallFlying()), "should start gliding with a chestplate and the elytra slot");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(10);
		context.takeScreenshot("16-gliding");
		check(server.computeOnServer(s -> player(s).isFallFlying()), "should still be gliding");

		// With No Durability off, gliding wears the elytra in the slot, not the chestplate.
		SotaTweaksConfig.get().noDurability.enabled = false;
		try {
			server.runCommand("tp @a 0 220 0");
			context.waitTicks(3);
			server.runOnServer(s -> player(s).tryToStartFallFlying());
			context.waitTicks(70);
			int elytraDamage = server.computeOnServer(s -> ExtraSlot.ELYTRA.get(player(s)).getDamageValue());
			int chestDamage = server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.CHEST).getDamageValue());
			check(elytraDamage > 0, "gliding should wear the elytra in the slot, damage: " + elytraDamage);
			check(chestDamage == 0, "gliding should not wear the chestplate, damage: " + chestDamage);
		} finally {
			SotaTweaksConfig.get().noDurability.enabled = true;
		}
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		useMirror(server);
		context.waitTicks(20);

		headgearEffects(context, server);
		totemSlot(context, server);

		// Without keep inventory, the slots' items drop on death like everything else.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			ExtraSlot.HEADGEAR.set(p, new ItemStack(Items.CARVED_PUMPKIN));
			ExtraSlot.TOTEM.set(p, new ItemStack(Items.TOTEM_OF_UNDYING));
			ExtraSlot.LIGHT.set(p, new ItemStack(Items.LANTERN));
			ExtraSlot.BACKPACK.set(p, new ItemStack(Backpack.ITEM));
		});
		SotaTweaksConfig.get().keepInventory.enabled = false;
		try {
			server.runCommand("kill @a");
			context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying());
			context.waitTicks(10);
			int dropped = server.computeOnServer(s -> s.overworld().getEntities(EntityTypes.ITEM,
					item -> item.getItem().is(Items.ELYTRA) || item.getItem().is(Items.CARVED_PUMPKIN)
							|| item.getItem().is(Items.TOTEM_OF_UNDYING) || item.getItem().is(Items.LANTERN) || item.getItem().is(Backpack.ITEM)).size());
			context.runOnClient(mc -> mc.player.respawn());
			server.waitFor(s -> player(s).isAlive());
			context.waitFor(mc -> mc.player != null && mc.player.isAlive());
			context.setScreen(() -> null);
			context.waitTicks(10);
			check(dropped == 5, "the elytra, headgear, totem, lantern and backpack should drop on death, dropped: " + dropped);
			for (ExtraSlot slot : ExtraSlot.values()) {
				check(server.computeOnServer(s -> slot.get(player(s)).isEmpty()), slot + " slot should be empty after dying");
			}
		} finally {
			SotaTweaksConfig.get().keepInventory.enabled = true;
		}
	}

	/**
	 * Torch Key: places a torch from the inventory where the player looks, and never the one in the
	 * light slot, even when that is the last torch.
	 */
	private static void torchKey(ClientGameTestContext context, TestServerContext server) {
		useMirror(server);
		context.waitTicks(20);
		BlockPos feet = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.getInventory().setItem(20, new ItemStack(Items.TORCH));
			ExtraSlot.LIGHT.set(p, new ItemStack(Items.TORCH));
			BlockPos pos = p.blockPosition();
			s.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			s.overworld().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
			p.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			return pos;
		});
		// The client owns the view direction and sends it every tick, so look down there.
		context.runOnClient(mc -> mc.player.setXRot(90f));
		context.waitTicks(10);
		boolean placed = server.computeOnServer(s -> TorchKey.place(player(s)));
		context.waitTicks(5);
		check(placed, "the torch key should place a torch");
		check(server.computeOnServer(s -> s.overworld().getBlockState(feet).is(Blocks.TORCH)), "a torch should stand on the block below");
		check(server.computeOnServer(s -> player(s).getInventory().countItem(Items.TORCH) == 0), "the inventory torch should be used");
		check(server.computeOnServer(s -> ExtraSlot.LIGHT.get(player(s)).is(Items.TORCH)), "the light slot torch should stay");

		server.runOnServer(s -> s.overworld().setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState()));
		boolean again = server.computeOnServer(s -> TorchKey.place(player(s)));
		check(!again, "with only the light slot torch left, the torch key should place nothing");
		check(server.computeOnServer(s -> ExtraSlot.LIGHT.get(player(s)).is(Items.TORCH)), "the light slot torch should still be there");
		context.runOnClient(mc -> mc.player.setXRot(0f));
	}

	/** Chest Search: fills a chest, opens it, searches by name, by enchantment and inside a shulker box. */
	private static void chestSearch(ClientGameTestContext context, TestServerContext server) {
		BlockPos chest = server.computeOnServer(s -> player(s).blockPosition().offset(2, 0, 0));
		server.runCommand("setblock " + chest.getX() + " " + chest.getY() + " " + chest.getZ() + " minecraft:chest{Items:["
				+ "{Slot:0b,id:\"minecraft:diamond\",count:5},"
				+ "{Slot:1b,id:\"minecraft:cobblestone\",count:64},"
				+ "{Slot:2b,id:\"minecraft:enchanted_book\",count:1,components:{\"minecraft:stored_enchantments\":{\"minecraft:mending\":1}}},"
				+ "{Slot:3b,id:\"minecraft:shulker_box\",count:1,components:{\"minecraft:container\":[{slot:0,item:{id:\"minecraft:diamond\",count:1}}]}},"
				+ "{Slot:13b,id:\"minecraft:oak_log\",count:32}]}");
		context.waitTicks(5);
		server.runOnServer(s -> player(s).openMenu((ChestBlockEntity) s.overworld().getBlockEntity(chest)));
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> ((ChestSearchField) screen(mc)).sotatweaks$searchField() != null),
				"the chest screen should have a search field");

		context.runOnClient(mc -> ((ChestSearchField) screen(mc)).sotatweaks$searchField().setValue("diamond"));
		context.waitTicks(3);
		context.takeScreenshot("20-chest-search");
		check(matchingSlots(context, "diamond") == 2, "\"diamond\" should match the diamonds and the shulker box with a diamond");
		check(matchingSlots(context, "mending") == 1, "\"mending\" should match the enchanted book");
		SotaTweaksConfig.get().chestSearch.searchInside = false;
		check(matchingSlots(context, "diamond") == 1, "without searching inside, only the diamonds should match");
		SotaTweaksConfig.get().chestSearch.searchInside = true;

		// The text stays for the next chest, with the "x" to clear it.
		context.setScreen(() -> null);
		context.waitTicks(5);
		server.runOnServer(s -> player(s).openMenu((ChestBlockEntity) s.overworld().getBlockEntity(chest)));
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> "diamond".equals(((ChestSearchField) screen(mc)).sotatweaks$searchField().getValue())),
				"the search text should still be there when a chest is opened again");
		check(context.computeOnClient(mc -> ((ChestSearchField) screen(mc)).sotatweaks$clearButton().visible),
				"the clear button should show while there is text");
		context.runOnClient(mc -> ((ChestSearchField) screen(mc)).sotatweaks$searchField().setValue(""));
		check(context.computeOnClient(mc -> !((ChestSearchField) screen(mc)).sotatweaks$clearButton().visible),
				"the clear button should hide when the field is empty");
		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	private static net.minecraft.client.gui.screens.Screen screen(Minecraft mc) {
		return mc.gui.screen();
	}

	/** Counts the open chest's slots that match a search. */
	private static int matchingSlots(ClientGameTestContext context, String query) {
		return context.computeOnClient(mc -> {
			int count = 0;
			for (Slot slot : ((ContainerScreen) screen(mc)).getMenu().slots) {
				if (!(slot.container instanceof net.minecraft.world.entity.player.Inventory) && ChestSearch.matches(slot.getItem(), query, 0)) {
					count++;
				}
			}
			return count;
		});
	}

	/**
	 * Permanent Ender Pearl: throwing it spawns a real ender pearl, keeps the item and starts the
	 * normal cooldown. Switched off, nothing is thrown.
	 */
	private static void permanentPearl(ClientGameTestContext context, TestServerContext server) {
		useMirror(server);
		context.waitTicks(20);
		server.runOnServer(s -> {
			player(s).getInventory().clearContent();
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PermanentPearl.ITEM));
		});
		context.waitTicks(10);
		context.takeScreenshot("21-permanent-pearl");
		float healthBefore = server.computeOnServer(s -> {
			player(s).setHealth(player(s).getMaxHealth());
			return player(s).getHealth();
		});
		Object[] thrown = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			int before = s.overworld().getEntities(EntityTypes.ENDER_PEARL, e -> true).size();
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
			int after = s.overworld().getEntities(EntityTypes.ENDER_PEARL, e -> true).size();
			ItemStack held = p.getMainHandItem();
			return new Object[] {after - before, held.is(PermanentPearl.ITEM) && held.getCount() == 1,
					p.getCooldowns().isOnCooldown(held)};
		});
		check((int) thrown[0] == 1, "throwing should spawn one ender pearl, spawned " + thrown[0]);
		check((boolean) thrown[1], "the permanent pearl should stay in the hand");
		check((boolean) thrown[2], "throwing should start the normal pearl cooldown");
		context.waitTicks(60);
		float healthAfter = server.computeOnServer(s -> player(s).getHealth());
		check(healthAfter >= healthBefore, "landing with the Perma Pearl should not hurt: " + healthBefore + " -> " + healthAfter);

		SotaTweaksConfig.get().permanentPearl.enabled = false;
		try {
			int spawned = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				int before = s.overworld().getEntities(EntityTypes.ENDER_PEARL, e -> true).size();
				p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
				return s.overworld().getEntities(EntityTypes.ENDER_PEARL, e -> true).size() - before;
			});
			check(spawned == 0, "a switched-off pearl should not be thrown");
		} finally {
			SotaTweaksConfig.get().permanentPearl.enabled = true;
		}
		server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
	}

	/**
	 * Companions: a tamed wolf killed by something else comes back next to its owner with its name;
	 * killed by its owner's own hit, it is gone for good.
	 */
	private static void companions(ClientGameTestContext context, TestServerContext server) {
		useMirror(server);
		context.waitTicks(20);
		SotaTweaksConfig.get().companions.delay = 0;
		try {
			server.runOnServer(s -> {
				ServerPlayer p = player(s);
				Wolf wolf = EntityTypes.WOLF.create(s.overworld(), EntitySpawnReason.COMMAND);
				wolf.setPos(p.getX() + 2, p.getY(), p.getZ());
				wolf.tame(p);
				wolf.setCustomName(Component.literal("Rex"));
				s.overworld().addFreshEntity(wolf);
			});
			context.waitTicks(5);
			server.runOnServer(s -> rex(s).forEach(w -> w.hurtServer(s.overworld(), s.overworld().damageSources().generic(), 1000f)));
			context.waitTicks(5);
			context.waitTicks(40);
			check(server.computeOnServer(s -> rex(s).size() == 1), "Rex should come back after being killed");
			check(server.computeOnServer(s -> rex(s).getFirst().isTame() && player(s).getUUID().equals(Companions.ownerOf(rex(s).getFirst()))),
					"Rex should still be tame and belong to the player");
			check(server.computeOnServer(s -> rex(s).getFirst().distanceTo(player(s)) < 6), "Rex should come back next to the player");
			check(server.computeOnServer(s -> Companions.pending(s).isEmpty()), "nothing should be waiting any more");

			server.runOnServer(s -> rex(s).forEach(w -> w.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 1000f)));
			context.waitTicks(40);
			check(server.computeOnServer(s -> rex(s).isEmpty() && Companions.pending(s).isEmpty()),
					"killed by the owner's own hit, Rex should be gone for good");
		} finally {
			SotaTweaksConfig.get().companions.delay = 300;
		}
	}

	private static List<? extends Wolf> rex(MinecraftServer server) {
		return server.overworld().getEntities(EntityTypes.WOLF,
				wolf -> wolf.isAlive() && wolf.getCustomName() != null && wolf.getCustomName().getString().equals("Rex"));
	}

	/**
	 * Backpack: overflow from a full inventory goes in, the panel slots read and write the item, the
	 * contents stay in the item when it is taken off, and nothing nests. Screenshots: the panel next
	 * to the window (small screen) and under it (GUI scale 1), and the backpack on the back.
	 */
	private static void backpack(ClientGameTestContext context, TestServerContext server) {
		useMirror(server);
		context.waitTicks(20);
		check(Backpack.allowed(new ItemStack(Items.SHULKER_BOX)) && !Backpack.allowed(new ItemStack(Backpack.ITEM))
				&& Backpack.allowed(new ItemStack(Items.DIAMOND)), "shulker boxes go into the backpack, other backpacks don't");
		boolean added = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			ExtraSlot.BACKPACK.set(p, new ItemStack(Backpack.ITEM));
			ExtraSlot.LIGHT.set(p, new ItemStack(Items.LANTERN));
			for (int i = 0; i < 36; i++) {
				p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
			}
			return p.getInventory().add(new ItemStack(Items.DIAMOND, 5));
		});
		context.waitTicks(5);
		check(added, "with a full inventory, the diamonds should be picked up into the backpack");
		check(server.computeOnServer(s -> backpackCount(ExtraSlot.BACKPACK.get(player(s)), Items.DIAMOND) == 5),
				"the backpack item should hold the 5 diamonds");

		// A panel slot writes into the item.
		server.runOnServer(s -> {
			for (Slot slot : player(s).inventoryMenu.slots) {
				if (slot instanceof BackpackSlot && !slot.hasItem()) {
					slot.set(new ItemStack(Items.GOLD_INGOT, 3));
					break;
				}
			}
		});
		check(server.computeOnServer(s -> backpackCount(ExtraSlot.BACKPACK.get(player(s)), Items.GOLD_INGOT) == 3),
				"a panel slot should write into the backpack");

		// Taken off, the items stay inside; worn again, they are back in the slots.
		ItemStack[] takenOff = new ItemStack[1];
		server.runOnServer(s -> {
			takenOff[0] = ExtraSlot.BACKPACK.get(player(s));
			ExtraSlot.BACKPACK.set(player(s), ItemStack.EMPTY);
		});
		check(backpackCount(takenOff[0], Items.DIAMOND) == 5, "the taken-off backpack should keep its diamonds");
		server.runOnServer(s -> ExtraSlot.BACKPACK.set(player(s), takenOff[0]));
		check(server.computeOnServer(s -> player(s).inventoryMenu.slots.stream()
						.anyMatch(slot -> slot instanceof BackpackSlot && slot.getItem().is(Items.DIAMOND))),
				"worn again, the diamonds should be in the panel slots");

		server.runOnServer(s -> {
			for (int i = 9; i < 36; i++) {
				player(s).getInventory().setItem(i, ItemStack.EMPTY);
			}
		});
		context.waitTicks(10);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("22-backpack-panel");
		// GUI scale 1: room for the 3 rows under the window instead of the side strip.
		context.runOnClient(mc -> {
			mc.options.guiScale().set(1);
			mc.resizeGui();
		});
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("22b-backpack-panel-below");
		check(context.computeOnClient(mc -> {
					var slots = mc.player.inventoryMenu.slots;
					int backpackBottom = slots.stream().filter(slot -> slot instanceof BackpackSlot).mapToInt(slot -> slot.y).max().orElse(0);
					int hotbar = slots.stream().filter(slot -> slot.container == mc.player.getInventory() && slot.getContainerSlot() == 0)
							.mapToInt(slot -> slot.y).findFirst().orElse(0);
					return hotbar > backpackBottom;
				}), "below, the hotbar should stay the bottom row, under the backpack rows");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(0);
			mc.resizeGui();
		});
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.player.inventoryMenu.slots.stream()
						.anyMatch(slot -> slot instanceof BackpackSlot && slot.isActive() && slot.getItem().is(Items.DIAMOND))),
				"the client should show the diamonds in the backpack panel");
		context.setScreen(() -> null);

		// In a chest: the backpack is there too, and shift-click goes chest -> inventory first,
		// backpack -> chest first.
		BlockPos chest = server.computeOnServer(s -> player(s).blockPosition().offset(0, 0, 2));
		server.runCommand("setblock " + chest.getX() + " " + chest.getY() + " " + chest.getZ()
				+ " minecraft:chest{Items:[{Slot:0b,id:\"minecraft:emerald\",count:4}]}");
		context.waitTicks(5);
		server.runOnServer(s -> player(s).openMenu((ChestBlockEntity) s.overworld().getBlockEntity(chest)));
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("27-chest-with-backpack");
		check(context.computeOnClient(mc -> mc.player.containerMenu.slots.stream()
						.anyMatch(slot -> slot instanceof BackpackSlot && slot.isActive() && slot.getItem().is(Items.DIAMOND))),
				"the chest screen should show the backpack with its diamonds");
		boolean[] moves = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			var menu = p.containerMenu;
			menu.quickMoveStack(p, 0); // the emeralds, chest slot 0
			boolean toInventory = p.getInventory().countItem(Items.EMERALD) == 4;
			int diamondSlot = -1;
			for (int i = 0; i < menu.slots.size(); i++) {
				if (menu.slots.get(i) instanceof BackpackSlot && menu.slots.get(i).getItem().is(Items.DIAMOND)) {
					diamondSlot = i;
				}
			}
			menu.quickMoveStack(p, diamondSlot);
			boolean toChest = menu.slots.get(0).getItem().is(Items.DIAMOND) || menu.slots.get(1).getItem().is(Items.DIAMOND);
			return new boolean[] {toInventory, toChest};
		});
		check(moves[0], "shift-click from the chest should fill the inventory first, not the backpack");
		check(moves[1], "shift-click from the backpack should move into the chest");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(1);
			mc.resizeGui();
		});
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("27b-chest-with-backpack-below");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(0);
			mc.resizeGui();
			mc.player.closeContainer(); // tells the server too, so the inventory syncs normally again
		});
		context.waitTicks(5);

		// Inventory Profiles Next counts the backpack as the player's storage, not as part of a container.
		check(context.computeOnClient(mc -> {
					var menu = mc.player.inventoryMenu;
					return ipnArea("getPlayerStorage", menu).stream().anyMatch(i -> menu.slots.get(i) instanceof BackpackSlot)
							&& ipnArea("getItemStorage", menu).stream().noneMatch(i -> menu.slots.get(i) instanceof BackpackSlot);
				}), "IPN should count the backpack as player storage");

		// The sort button: merges and orders the contents.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			List<ItemStack> mixed = List.of(new ItemStack(Items.STONE, 10), new ItemStack(Items.APPLE, 3), new ItemStack(Items.STONE, 20));
			ItemStack worn = ExtraSlot.BACKPACK.get(p).copy();
			worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(mixed));
			ExtraSlot.BACKPACK.set(p, worn);
		});
		context.waitTicks(5);
		context.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
				new io.github.sotadevop.sotatweaks.backpack.SortBackpackPayload()));
		context.waitTicks(10);
		check(server.computeOnServer(s -> {
			List<ItemStack> items = ExtraSlot.BACKPACK.get(player(s)).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
					.nonEmptyItemCopyStream().toList();
			return items.size() == 2 && items.stream().anyMatch(stack -> stack.is(Items.STONE) && stack.getCount() == 30);
		}), "sorting should merge the two stone stacks");

		// The backpack counts as inventory: arrows for a bow, torches for the Torch Key.
		boolean[] asInventory = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			ItemStack worn = ExtraSlot.BACKPACK.get(p).copy();
			worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
					List.of(new ItemStack(Items.ARROW, 5), new ItemStack(Items.TORCH, 3))));
			ExtraSlot.BACKPACK.set(p, worn);
			boolean arrows = p.getProjectile(new ItemStack(Items.BOW)).is(Items.ARROW);
			boolean torches = Backpack.find(p, stack -> stack.is(TorchKey.TORCHES)).is(Items.TORCH);
			return new boolean[] {arrows, torches};
		});
		check(asInventory[0], "a bow should find arrows in the backpack");
		check(asInventory[1], "the Torch Key should find torches in the backpack");

		// Other screens with the inventory: a crafting table shows the backpack too.
		BlockPos table = chest.offset(2, 0, 0);
		server.runCommand("setblock " + table.getX() + " " + table.getY() + " " + table.getZ() + " minecraft:crafting_table");
		context.waitTicks(5);
		server.runOnServer(s -> player(s).openMenu(s.overworld().getBlockState(table).getMenuProvider(s.overworld(), table)));
		context.waitForScreen(CraftingScreen.class);
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("29-crafting-with-backpack");
		// The sort button with a real mouse click: put two partial stacks back, click, they merge.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack worn = ExtraSlot.BACKPACK.get(p).copy();
			worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
					List.of(new ItemStack(Items.STONE, 10), new ItemStack(Items.APPLE, 3), new ItemStack(Items.STONE, 20))));
			ExtraSlot.BACKPACK.set(p, worn);
		});
		context.waitTicks(5);
		// With IPN installed (as in this test run) there is no sort button; IPN sorts the backpack.
		check(context.computeOnClient(mc -> BackpackPanel.sortButtonPosition(
						(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen()) == null),
				"with IPN installed there should be no backpack sort button");
		context.runOnClient(mc -> ClientPlayNetworking.send(new io.github.sotadevop.sotatweaks.backpack.SortBackpackPayload()));
		context.waitTicks(10);
		check(server.computeOnServer(s -> ExtraSlot.BACKPACK.get(player(s)).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
						.nonEmptyItemCopyStream().anyMatch(stack -> stack.is(Items.STONE) && stack.getCount() == 30)),
				"sorting should merge the stone stacks");
		check(context.computeOnClient(mc -> mc.player.containerMenu.slots.stream().filter(slot -> slot instanceof BackpackSlot).count() == 27),
				"the crafting table should have the 27 backpack slots");
		boolean[] crafting = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			var menu = p.containerMenu;
			int stoneSlot = -1;
			for (int i = 0; i < menu.slots.size(); i++) {
				if (menu.slots.get(i) instanceof BackpackSlot && menu.slots.get(i).getItem().is(Items.STONE)) {
					stoneSlot = i;
				}
			}
			menu.quickMoveStack(p, stoneSlot);
			// Like from the inventory: into the crafting grid or the inventory, out of the backpack.
			boolean toInventory = !menu.slots.get(stoneSlot).hasItem();
			// Inventory -> vanilla's rule (main rows to the hotbar), never into the backpack.
			p.getInventory().setItem(20, new ItemStack(Items.REDSTONE, 5));
			int redstoneSlot = -1;
			for (int i = 0; i < menu.slots.size(); i++) {
				if (menu.slots.get(i).container == p.getInventory() && menu.slots.get(i).getContainerSlot() == 20) {
					redstoneSlot = i;
				}
			}
			menu.quickMoveStack(p, redstoneSlot);
			boolean notIntoBackpack = menu.slots.stream().noneMatch(slot -> slot instanceof BackpackSlot && slot.getItem().is(Items.REDSTONE));
			return new boolean[] {toInventory, notIntoBackpack};
		});
		check(crafting[0], "shift-click from the backpack at the crafting table should move it like from the inventory");
		check(crafting[1], "shift-click from the inventory at the crafting table must not fill the backpack");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(1);
			mc.resizeGui();
		});
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("29b-crafting-with-backpack-below");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(0);
			mc.resizeGui();
			mc.player.closeContainer();
		});
		context.waitTicks(5);

		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(10);
		context.takeScreenshot("23-backpack-on-back");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
	}

	/** The slot indices of one of IPN's areas in a menu (via reflection; IPN is only in the dev run). */
	@SuppressWarnings("unchecked")
	private static List<Integer> ipnArea(String getter, net.minecraft.world.inventory.AbstractContainerMenu menu) {
		try {
			Class<?> types = Class.forName("org.anti_ad.mc.ipnext.inventory.AreaTypes");
			Object area = types.getMethod(getter).invoke(types.getField("INSTANCE").get(null));
			Object items = Class.forName("org.anti_ad.mc.ipnext.inventory.AreaType").getMethod("getItemArea",
					net.minecraft.world.inventory.AbstractContainerMenu.class, List.class).invoke(area, menu, menu.slots);
			return (List<Integer>) items.getClass().getMethod("getSlotIndices").invoke(items);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("could not ask IPN", e);
		}
	}

	/** IPN's "move matching items to the container" and the inventory's search field, with the backpack. */
	private static void ipnAndInventorySearch(ClientGameTestContext context, TestServerContext server) {
		BlockPos chest = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos pos = p.blockPosition().offset(-2, 0, 0);
			s.overworld().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
			((ChestBlockEntity) s.overworld().getBlockEntity(pos)).setItem(0, new ItemStack(Items.COBBLESTONE, 1));
			for (int i = 0; i < 36; i++) {
				p.getInventory().setItem(i, ItemStack.EMPTY);
			}
			ItemStack pack = new ItemStack(Backpack.ITEM);
			pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE, 20),
					new ItemStack(Items.DIRT, 5), new ItemStack(Items.SHULKER_BOX))));
			ExtraSlot.BACKPACK.set(p, pack);
			p.openMenu((ChestBlockEntity) s.overworld().getBlockEntity(pos));
			return pos;
		});
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(10);
		context.runOnClient(mc -> {
			try {
				Class<?> actions = Class.forName("org.anti_ad.mc.ipnext.inventory.GeneralInventoryActions");
				actions.getMethod("doMoveMatch").invoke(actions.getField("INSTANCE").get(null));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError("could not run IPN's move matching", e);
			}
		});
		context.waitTicks(20);
		int[] moved = server.computeOnServer(s -> new int[] {
				backpackCount(ExtraSlot.BACKPACK.get(player(s)), Items.COBBLESTONE),
				((ChestBlockEntity) s.overworld().getBlockEntity(chest)).countItem(Items.COBBLESTONE),
				backpackCount(ExtraSlot.BACKPACK.get(player(s)), Items.DIRT)});
		check(moved[0] == 0 && moved[1] == 21 && moved[2] == 5,
				"IPN move matching should take the cobblestone from the backpack into the chest: backpack " + moved[0]
						+ ", chest " + moved[1] + ", dirt " + moved[2]);
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(5);

		// The inventory's search field also looks through the backpack.
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.runOnClient(mc -> {
			mc.gui.toastManager().clear();
			((io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearchField) mc.gui.screen()).sotatweaks$searchField().setValue("dirt");
		});
		context.waitTicks(2);
		context.takeScreenshot("43-inventory-search");
		// With the recipe book open the window moves right; the field moves with it.
		context.runOnClient(mc -> {
			var screen = (net.minecraft.client.gui.screens.inventory.InventoryScreen) mc.gui.screen();
			screen.children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.ImageButton)
					.map(w -> (net.minecraft.client.gui.components.ImageButton) w).findFirst()
					.ifPresent(b -> b.onPress(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN, 0, 0)));
		});
		context.waitTicks(5);
		context.takeScreenshot("43b-inventory-search-recipe-book");
		check(context.computeOnClient(mc -> {
			var accessor = (AbstractContainerScreenAccessor) mc.gui.screen();
			var field = ((io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearchField) mc.gui.screen()).sotatweaks$searchField();
			return field.getX() + field.getWidth() <= accessor.sotatweaks$leftPos() + accessor.sotatweaks$imageWidth()
					&& field.getX() >= accessor.sotatweaks$leftPos();
		}), "the inventory search field should stay above the window with the recipe book open");
		context.runOnClient(mc -> ((io.github.sotadevop.sotatweaks.client.chestsearch.ChestSearchField) mc.gui.screen())
				.sotatweaks$searchField().setValue(""));
		context.setScreen(() -> null);
		// "Below" layout: putting the backpack on while the inventory is open moves its rows under the window.
		context.runOnClient(mc -> {
			mc.options.guiScale().set(1);
			mc.resizeGui();
		});
		ItemStack[] pack = new ItemStack[1];
		server.runOnServer(s -> {
			pack[0] = ExtraSlot.BACKPACK.get(player(s));
			ExtraSlot.BACKPACK.set(player(s), ItemStack.EMPTY);
		});
		context.waitTicks(5);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(5);
		server.runOnServer(s -> ExtraSlot.BACKPACK.set(player(s), pack[0]));
		context.waitTicks(10);
		check(context.computeOnClient(mc -> ((io.github.sotadevop.sotatweaks.client.backpack.BackpackScreen) mc.gui.screen())
						.sotatweaks$backpackBelow()),
				"putting the backpack on with the inventory open should use the Below layout");
		context.takeScreenshot("44-backpack-on-below");
		context.runOnClient(mc -> {
			mc.options.guiScale().set(0);
			mc.resizeGui();
		});
		context.setScreen(() -> null);
		server.runOnServer(s -> {
			ExtraSlot.BACKPACK.set(player(s), ItemStack.EMPTY);
			s.overworld().setBlockAndUpdate(chest, Blocks.AIR.defaultBlockState());
		});
	}

	private static int backpackCount(ItemStack backpack, net.minecraft.world.item.Item item) {
		ItemContainerContents contents = backpack.get(DataComponents.CONTAINER);
		return contents == null ? 0 : contents.nonEmptyItemCopyStream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/**
	 * Appearance: hidden gear reaches the server (so other players see it hidden too); hidden armor
	 * only changes the own view. Screenshots before and after hiding.
	 */
	private static void appearance(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
			ExtraSlot.TOTEM.set(p, new ItemStack(Items.TOTEM_OF_UNDYING));
			ExtraSlot.LIGHT.set(p, new ItemStack(Items.LANTERN));
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("25-appearance-all-shown");

		SotaTweaksConfig.Appearance config = SotaTweaksConfig.get().appearance;
		context.runOnClient(mc -> {
			config.helmet = false;
			config.totem = false;
			AppearanceClient.send();
		});
		context.waitTicks(10);
		check(server.computeOnServer(s -> GearVisibility.hidden(player(s), ExtraSlot.TOTEM)),
				"the server should know the totem is hidden, so other players see it hidden");
		check(!server.computeOnServer(s -> GearVisibility.hidden(player(s), ExtraSlot.LIGHT)), "the light should still show");
		check(context.computeOnClient(mc -> GearVisibility.hidden(mc.player, ExtraSlot.TOTEM)),
				"the hidden totem should come back to the clients");
		check(context.computeOnClient(mc -> EquipmentSlotsClient.headItemToDraw(mc.player, EquipmentSlot.HEAD,
				mc.player.getItemBySlot(EquipmentSlot.HEAD)).isEmpty()), "the hidden helmet should not be drawn in the own view");
		check(context.computeOnClient(mc -> !EquipmentSlotsClient.headItemToDraw(mc.player, EquipmentSlot.CHEST,
				mc.player.getItemBySlot(EquipmentSlot.CHEST)).isEmpty()), "the chestplate should still be drawn");
		check(server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)),
				"hiding must not take the helmet off");
		context.takeScreenshot("26-appearance-helmet-and-totem-hidden");

		context.runOnClient(mc -> {
			config.helmet = true;
			config.totem = true;
			AppearanceClient.send();
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
		context.waitTicks(5);
	}

	/** With LambDynamicLights in the dev run, the light slot integration must have been picked up. */
	private static void lambDynamicLights(ClientGameTestContext context) {
		if (FabricLoader.getInstance().isModLoaded("lambdynlights")) {
			check(LambDynLightsCompat.initialized, "LambDynamicLights should call the light slot integration");
		}
	}

	/**
	 * Checks where the shown slots are, in body order: a column above the offhand, top to bottom
	 * (vanilla textures, up to three slots), or a row above the armor, left to right.
	 */
	private static void checkLayout(ClientGameTestContext context, boolean column) {
		String layout = context.computeOnClient(mc -> {
			StringBuilder positions = new StringBuilder();
			for (Slot slot : EquipmentSlotsClient.shownSlots(mc.player.inventoryMenu)) {
				positions.append(EquipmentSlotsClient.typeOf(slot)).append('@').append(slot.x).append(',').append(slot.y).append(' ');
			}
			return positions.toString().trim();
		});
		String expected = context.computeOnClient(mc -> {
			List<Slot> shown = EquipmentSlotsClient.shownSlots(mc.player.inventoryMenu);
			// The row above the armor: in a window-style panel, or with Recolourful Containers right above its armor panel.
			int rowY = Skin.get().recolourful() ? -19 : -24;
			StringBuilder positions = new StringBuilder();
			for (int i = 0; i < shown.size(); i++) {
				positions.append(EquipmentSlotsClient.typeOf(shown.get(i))).append('@')
						.append(column ? "77," + (62 - 18 * (shown.size() - i)) : (8 + 18 * i) + "," + rowY).append(' ');
			}
			return positions.toString().trim();
		});
		check(layout.equals(expected), "slot layout should be " + expected + ", was " + layout);
	}

	/** Mob head: skeletons see you at half the distance. Carved pumpkin: Endermen ignore your gaze. */
	private static void headgearEffects(ClientGameTestContext context, TestServerContext server) {
		double[] visibility = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			Skeleton skeleton = EntityTypes.SKELETON.create(s.overworld(), EntitySpawnReason.COMMAND);
			skeleton.setPos(p.getX() + 3, p.getY(), p.getZ());
			ExtraSlot.HEADGEAR.set(p, ItemStack.EMPTY);
			double without = p.getVisibilityPercent(s.overworld(), skeleton);
			ExtraSlot.HEADGEAR.set(p, new ItemStack(Items.SKELETON_SKULL));
			double with = p.getVisibilityPercent(s.overworld(), skeleton);
			return new double[] {without, with};
		});
		check(Math.abs(visibility[1] - visibility[0] * 0.5) < 1e-6,
				"a skeleton skull in the headgear slot should halve skeleton visibility: " + visibility[0] + " -> " + visibility[1]);

		boolean[] stared = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			Enderman enderman = EntityTypes.ENDERMAN.create(s.overworld(), EntitySpawnReason.COMMAND);
			enderman.setPos(p.getX() + 4, p.getY(), p.getZ());
			p.lookAt(EntityAnchorArgument.Anchor.EYES, enderman.getEyePosition());
			try {
				Method staredBy = Enderman.class.getDeclaredMethod("isBeingStaredBy", Player.class);
				staredBy.setAccessible(true);
				ExtraSlot.HEADGEAR.set(p, ItemStack.EMPTY);
				boolean without = (boolean) staredBy.invoke(enderman, p);
				ExtraSlot.HEADGEAR.set(p, new ItemStack(Items.CARVED_PUMPKIN));
				boolean with = (boolean) staredBy.invoke(enderman, p);
				return new boolean[] {without, with};
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
		check(stared[0], "without a pumpkin, looking at the Enderman should count as staring");
		check(!stared[1], "with a pumpkin in the headgear slot, the Enderman should not notice the stare");
		context.waitTicks(10);
		context.takeScreenshot("19-pumpkin-overlay");
	}

	/** A totem in the slot saves you, and is used before one held in the hand. */
	private static void totemSlot(ClientGameTestContext context, TestServerContext server) {
		boolean[] result = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			ExtraSlot.TOTEM.set(p, new ItemStack(Items.TOTEM_OF_UNDYING));
			p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			p.hurtServer(s.overworld(), s.overworld().damageSources().generic(), 1000f);
			return new boolean[] {p.isAlive(), ExtraSlot.TOTEM.get(p).isEmpty(), p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)};
		});
		context.waitTicks(20);
		check(result[0], "the totem slot should save the player");
		check(result[1], "the totem in the slot should be used up");
		check(result[2], "the totem held in the offhand should stay (the slot goes first)");
		server.runOnServer(s -> player(s).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
	}

	/**
	 * If CI provides a resource pack (SOTA_TEST_PACK, Recolourful Containers DARK, downloaded at run
	 * time and never committed), turns it on and takes the inventory screenshots again. That pack
	 * fills the spot above the offhand, so Auto must move the slot above the armor.
	 */
	private static void withResourcePack(ClientGameTestContext context, TestServerContext server) {
		String pack = System.getenv("SOTA_TEST_PACK");
		if (pack == null || !Files.exists(Path.of(pack))) {
			return;
		}
		String id = "file/test_pack.zip";
		AtomicReference<CompletableFuture<Void>> reload = new AtomicReference<>();
		context.runOnClient(mc -> {
			try {
				Files.copy(Path.of(pack), mc.getResourcePackDirectory().resolve("test_pack.zip"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			PackRepository repository = mc.getResourcePackRepository();
			repository.reload();
			List<String> selected = new ArrayList<>(repository.getSelectedIds());
			selected.add(id);
			repository.setSelected(selected);
			reload.set(mc.reloadResourcePacks());
		});
		context.waitFor(mc -> reload.get().isDone(), 2400);
		// The "Mojang Studios" loading overlay fades out for a few seconds after the reload.
		context.waitTicks(120);

		check(context.computeOnClient(mc -> Skin.get().recolourful()), "Recolourful Containers should be detected");
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.takeScreenshot("17-inventory-resource-pack");
		context.setScreen(() -> null);
		server.runCommand("gamemode creative @a");
		context.waitTicks(10);
		openCreativeInventoryTabNextTime();
		context.setScreen(() -> new CreativeModeInventoryScreen(Minecraft.getInstance().player,
				Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(10);
		context.takeScreenshot("18-creative-resource-pack");
		context.setScreen(() -> null);
		server.runCommand("gamemode survival @a");
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(5);
		checkLayout(context, false);
		context.setScreen(() -> null);

		AtomicReference<CompletableFuture<Void>> back = new AtomicReference<>();
		context.runOnClient(mc -> {
			PackRepository repository = mc.getResourcePackRepository();
			List<String> selected = new ArrayList<>(repository.getSelectedIds());
			selected.remove(id);
			repository.setSelected(selected);
			back.set(mc.reloadResourcePacks());
		});
		context.waitFor(mc -> back.get().isDone(), 2400);
		context.waitTicks(120);
	}

	/**
	 * The creative screen opens on the tab that was selected last (a private static field), which is
	 * the first tab in a fresh game. Sets it to the survival inventory tab, where the elytra slot is.
	 */
	/**
	 * Chosen enchanting: a table with 15 bookshelves (power 30), a sword and lapis. Choices go
	 * through the menu's button ids, like the screen's level buttons send them.
	 */
	private static void enchanting(ClientGameTestContext context, TestServerContext server) {
		useMirror(server);
		context.waitTicks(20);
		BlockPos table = server.computeOnServer(s -> player(s).blockPosition().offset(0, 0, 4));
		int x = table.getX();
		int y = table.getY();
		int z = table.getZ();
		server.runCommand("fill " + (x - 2) + " " + y + " " + (z - 2) + " " + (x + 2) + " " + (y + 1) + " " + (z + 2) + " minecraft:bookshelf");
		server.runCommand("fill " + (x - 1) + " " + y + " " + (z - 1) + " " + (x + 1) + " " + (y + 1) + " " + (z + 1) + " minecraft:air");
		server.runCommand("setblock " + x + " " + y + " " + z + " minecraft:enchanting_table");
		context.waitTicks(5);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.setExperienceLevels(30);
			p.openMenu(s.overworld().getBlockState(table).getMenuProvider(s.overworld(), table));
		});
		context.waitForScreen(EnchantmentScreen.class);
		server.runOnServer(s -> {
			EnchantmentMenu menu = (EnchantmentMenu) player(s).containerMenu;
			menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
			menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 10));
		});
		context.waitTicks(10);
		check(context.computeOnClient(mc -> ((EnchantingTable) mc.player.containerMenu).sotatweaks$power() == EnchantChoice.MAX_POWER),
				"15 bookshelves should give the table full power on the client");
		check(server.computeOnServer(s -> java.util.Arrays.stream(((EnchantmentMenu) player(s).containerMenu).costs).allMatch(c -> c == 0)),
				"vanilla's random offers should be off");
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("28-enchanting-list");
		check(context.computeOnClient(mc -> mc.player.containerMenu.slots.stream()
						.filter(slot -> slot instanceof io.github.sotadevop.sotatweaks.equipment.WornArmorSlot).count() == 4),
				"the enchanting table should show the 4 armor slots");

		boolean sharpness = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			EnchantmentMenu menu = (EnchantmentMenu) p.containerMenu;
			var registry = EnchantChoice.registry(s.registryAccess());
			menu.clickMenuButton(p, EnchantChoice.buttonId(registry, registry.getOrThrow(Enchantments.SHARPNESS), 5));
			boolean smite = menu.clickMenuButton(p, EnchantChoice.buttonId(registry, registry.getOrThrow(Enchantments.SMITE), 1));
			ItemStack sword = menu.getSlot(0).getItem();
			return EnchantmentHelper.getItemEnchantmentLevel(registry.getOrThrow(Enchantments.SHARPNESS), sword) == 5
					&& !smite && p.experienceLevel == 27 && menu.getSlot(1).getItem().getCount() == 7;
		});
		check(sharpness, "Sharpness V should cost 3 levels and 3 lapis, and Smite should then be blocked");

		// Through the network, as the screen sends it: Unbreaking III, 3 + 1 levels (one enchantment already on).
		context.runOnClient(mc -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,
				EnchantChoice.buttonId(EnchantChoice.registry(mc.player.registryAccess()),
						EnchantChoice.registry(mc.player.registryAccess()).getOrThrow(Enchantments.UNBREAKING), 3)));
		context.waitTicks(10);
		check(server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			var registry = EnchantChoice.registry(s.registryAccess());
			return EnchantmentHelper.getItemEnchantmentLevel(registry.getOrThrow(Enchantments.UNBREAKING), p.containerMenu.getSlot(0).getItem()) == 3
					&& p.experienceLevel == 23;
		}), "Unbreaking III chosen on the screen should be applied for 4 levels");
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("28b-enchanting-after");

		boolean book = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			EnchantmentMenu menu = (EnchantmentMenu) p.containerMenu;
			p.setExperienceLevels(30); // Mending needs level 25
			menu.getSlot(0).set(new ItemStack(Items.BOOK));
			var registry = EnchantChoice.registry(s.registryAccess());
			var mending = registry.getOrThrow(Enchantments.MENDING);
			menu.clickMenuButton(p, EnchantChoice.buttonId(registry, mending, 1));
			ItemStack result = menu.getSlot(0).getItem();
			var stored = result.get(DataComponents.STORED_ENCHANTMENTS);
			return result.is(Items.ENCHANTED_BOOK) && stored != null && stored.getLevel(mending) == 1;
		});
		check(book, "a book should become an enchanted book with Mending");

		// The backpack works like the inventory: shift-click a sword in it goes into the table.
		boolean intoTable = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			EnchantmentMenu menu = (EnchantmentMenu) p.containerMenu;
			ItemStack held = menu.getSlot(0).getItem().copy();
			menu.getSlot(0).set(ItemStack.EMPTY);
			ExtraSlot.BACKPACK.set(p, new ItemStack(Backpack.ITEM));
			int swordSlot = -1;
			for (int i = 0; i < menu.slots.size(); i++) {
				if (menu.slots.get(i) instanceof BackpackSlot) {
					menu.slots.get(i).set(new ItemStack(Items.IRON_SWORD));
					swordSlot = i;
					break;
				}
			}
			menu.quickMoveStack(p, swordSlot);
			boolean ok = menu.getSlot(0).getItem().is(Items.IRON_SWORD) && !menu.slots.get(swordSlot).hasItem();
			menu.getSlot(0).set(held);
			return ok;
		});
		check(intoTable, "shift-click from the backpack should put a sword into the enchanting table");

		// A real mouse click on a level button, like a player: Knockback I on a new sword.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setExperienceLevels(30);
			((EnchantmentMenu) p.containerMenu).getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
		});
		context.waitTicks(10);
		double[] target = context.computeOnClient(mc -> {
			EnchantList list = ((EnchantListScreen) mc.gui.screen()).sotatweaks$enchantList();
			double scale = mc.getWindow().getGuiScale();
			for (EnchantList.Chip chip : list.chips()) {
				if (chip.option().enchantment().is(Enchantments.KNOCKBACK) && chip.level() == 1) {
					return new double[] {(chip.x() + chip.width() / 2.0) * scale, (chip.y() + 5) * scale};
				}
			}
			return null;
		});
		check(target != null, "the list should show Knockback I for a sword");
		context.getInput().setCursorPos(target[0], target[1]);
		context.waitTicks(2);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot("28c-enchanting-hover");
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
		check(server.computeOnServer(s -> EnchantmentHelper.getItemEnchantmentLevel(
						EnchantChoice.registry(s.registryAccess()).getOrThrow(Enchantments.KNOCKBACK),
						player(s).containerMenu.getSlot(0).getItem()) == 0),
				"picking a level must not enchant yet; the offer has to be confirmed");
		// Confirm: the picked level now sits in the table's first offer slot.
		double[] offer = context.computeOnClient(mc -> {
			AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) mc.gui.screen();
			double scale = mc.getWindow().getGuiScale();
			return new double[] {(pos.sotatweaks$leftPos() + 60 + 54) * scale, (pos.sotatweaks$topPos() + 14 + 9) * scale};
		});
		context.getInput().setCursorPos(offer[0], offer[1]);
		context.waitTicks(2);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.takeScreenshot("28d-enchanting-confirm");
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
		check(server.computeOnServer(s -> EnchantmentHelper.getItemEnchantmentLevel(
						EnchantChoice.registry(s.registryAccess()).getOrThrow(Enchantments.KNOCKBACK),
						player(s).containerMenu.getSlot(0).getItem()) == 1),
				"picking Knockback I and clicking the offer should enchant the sword");
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(5);
	}

	/** Dimension Globe: add waypoints, list and grid views, the edit screen, travel. */
	private static void dimensionGlobe(ClientGameTestContext context, TestServerContext server) {
		useMirror(server);
		context.waitTicks(20);
		server.runOnServer(s -> player(s).getInventory().add(new ItemStack(DimensionGlobe.ITEM)));
		BlockPos home = server.computeOnServer(s -> player(s).blockPosition());
		context.runOnClient(mc -> {
			ClientPlayNetworking.send(WaypointPayload.add("Home", BuiltInRegistries.ITEM.getKey(Items.CAMPFIRE), DyeColor.RED.getId()));
			ClientPlayNetworking.send(WaypointPayload.add("Diamond Mine", BuiltInRegistries.ITEM.getKey(Items.DIAMOND_PICKAXE), DyeColor.LIGHT_BLUE.getId()));
			ClientPlayNetworking.send(WaypointPayload.add("Farm", BuiltInRegistries.ITEM.getKey(Items.WHEAT), DyeColor.LIME.getId()));
			ClientPlayNetworking.send(WaypointPayload.add("Village with a very long name", BuiltInRegistries.ITEM.getKey(Items.EMERALD), DyeColor.GREEN.getId()));
		});
		context.waitTicks(10);
		check(context.computeOnClient(mc -> DimensionGlobe.waypoints(mc.player).size() == 4), "the client should have the 4 synced waypoints");
		java.util.UUID mine = context.computeOnClient(mc -> DimensionGlobe.waypoints(mc.player).get(1).id());
		context.runOnClient(mc -> {
			ClientPlayNetworking.send(WaypointPayload.move(mine, -1, false));
			ClientPlayNetworking.send(WaypointPayload.simple(WaypointPayload.Action.FAVORITE, mine));
		});
		context.waitTicks(10);
		check(context.computeOnClient(mc -> DimensionGlobe.waypoints(mc.player).getFirst().id().equals(mine)
				&& DimensionGlobe.waypoints(mc.player).getFirst().favorite()), "moving up and favorite should apply");
		context.runOnClient(mc -> SotaTweaksConfig.get().dimensionGlobe.grid = false);
		context.runOnClient(mc -> GlobeScreen.open());
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.takeScreenshot("30-globe-list");
		context.runOnClient(mc -> {
			SotaTweaksConfig.get().dimensionGlobe.grid = true;
			GlobeScreen.open();
		});
		context.waitTicks(10);
		context.takeScreenshot("30b-globe-grid");
		context.runOnClient(mc -> {
			SotaTweaksConfig.get().dimensionGlobe.grid = false;
			mc.setScreenAndShow(new WaypointEditScreen(new GlobeScreen(), null));
		});
		context.waitTicks(10);
		context.takeScreenshot("30c-globe-new-waypoint");
		context.setScreen(() -> null);
		// Travel: go away, then back to "Home".
		server.runCommand("tp @a ~200 ~ ~200");
		context.waitTicks(20);
		java.util.UUID homeId = context.computeOnClient(mc -> DimensionGlobe.waypoints(mc.player).stream()
				.filter(w -> w.name().equals("Home")).findFirst().orElseThrow().id());
		context.runOnClient(mc -> ClientPlayNetworking.send(WaypointPayload.simple(WaypointPayload.Action.TRAVEL, homeId)));
		context.waitTicks(20);
		check(server.computeOnServer(s -> player(s).blockPosition().distSqr(home) < 4), "travel should bring the player to Home");
	}

	/** Whistle: a tamed, sitting, named wolf far away comes when called. */
	private static void whistle(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().add(new ItemStack(Whistle.ITEM));
			for (String name : new String[] {"Luna", "Bello"}) {
				Wolf wolf = EntityTypes.WOLF.create(s.overworld(), EntitySpawnReason.COMMAND);
				wolf.snapTo(p.getX() + 40, p.getY(), p.getZ() + (name.equals("Luna") ? 0 : 2), 0, 0);
				wolf.tame(p);
				wolf.setCustomName(Component.literal(name));
				wolf.setOrderedToSit(true);
				s.overworld().addFreshEntity(wolf);
			}
			var horse = EntityTypes.HORSE.create(s.overworld(), EntitySpawnReason.COMMAND);
			horse.snapTo(p.getX() + 40, p.getY(), p.getZ() + 5, 0, 0);
			horse.tameWithName(p);
			s.overworld().addFreshEntity(horse);
		});
		context.waitTicks(10);
		context.runOnClient(mc -> {
			SotaTweaksConfig.get().whistle.grid = false;
			WhistleScreen.open();
		});
		context.waitFor(mc -> WhistleScreen.pets() != null, 200);
		check(context.computeOnClient(mc -> WhistleScreen.pets().size() >= 3), "the whistle should list the 2 wolves and the horse");
		context.waitTicks(10);
		context.runOnClient(mc -> WhistleScreen.pets().stream().filter(pet -> pet.name().equals("Luna")).findFirst()
				.ifPresent(pet -> SotaTweaksConfig.get().whistle.favorites.add(pet.id().toString())));
		context.waitTicks(2);
		context.takeScreenshot("31-whistle-list");
		context.runOnClient(mc -> {
			SotaTweaksConfig.get().whistle.grid = true;
			mc.setScreenAndShow(new WhistleScreen());
		});
		context.waitTicks(10);
		context.takeScreenshot("31b-whistle-grid");
		context.runOnClient(mc -> SotaTweaksConfig.get().whistle.grid = false);
		java.util.UUID luna = context.computeOnClient(mc -> WhistleScreen.pets().stream()
				.filter(pet -> pet.name().equals("Luna")).findFirst().orElseThrow().id());
		context.setScreen(() -> null);
		context.runOnClient(mc -> ClientPlayNetworking.send(new WhistlePayloads.Summon(luna)));
		context.waitTicks(20);
		// The horse's inventory shows the backpack too.
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			ExtraSlot.BACKPACK.set(p, new ItemStack(Backpack.ITEM));
			for (var entity : s.overworld().getAllEntities()) {
				if (entity instanceof net.minecraft.world.entity.animal.equine.AbstractHorse horse) {
					horse.snapTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
					horse.openCustomInventoryScreen(p);
					break;
				}
			}
		});
		context.waitTicks(10);
		check(context.computeOnClient(mc -> mc.player.containerMenu instanceof net.minecraft.world.inventory.HorseInventoryMenu
						&& mc.player.containerMenu.slots.stream().filter(slot -> slot instanceof BackpackSlot).count() == 27),
				"the horse inventory should be open and have the backpack slots");
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.takeScreenshot("32-horse-with-backpack");
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(5);
		String lunaState = server.computeOnServer(s -> {
			ServerPlayer p = player(s);
			var wolf = (Wolf) s.overworld().getEntity(luna);
			return wolf == null ? "not found" : "distance=" + wolf.distanceTo(p) + " sitting=" + wolf.isOrderedToSit();
		});
		check(lunaState.contains("sitting=false") && !lunaState.contains("not found")
				&& Double.parseDouble(lunaState.replaceAll(".*distance=([0-9.E-]+).*", "$1")) < 10,
				"Luna should come to the player and stand up: " + lunaState);
		// Home: set it here, walk away, call Luna, send her home: she sits there.
		BlockPos lunaHome = server.computeOnServer(s -> player(s).blockPosition());
		context.runOnClient(mc -> ClientPlayNetworking.send(new WhistlePayloads.Home(luna, false)));
		context.waitTicks(5);
		server.runCommand("tp @a ~30 ~ ~");
		context.waitTicks(10);
		context.runOnClient(mc -> ClientPlayNetworking.send(new WhistlePayloads.Summon(luna)));
		context.waitTicks(10);
		context.runOnClient(mc -> ClientPlayNetworking.send(new WhistlePayloads.Home(luna, true)));
		context.waitTicks(10);
		String homeState = server.computeOnServer(s -> {
			var wolf = (Wolf) s.overworld().getEntity(luna);
			return wolf == null ? "not found" : "distance=" + Math.sqrt(wolf.blockPosition().distSqr(lunaHome)) + " sitting=" + wolf.isOrderedToSit();
		});
		check(homeState.contains("sitting=true") && Double.parseDouble(homeState.replaceAll(".*distance=([0-9.E-]+).*", "$1")) < 2,
				"Luna should be sent home and sit: " + homeState);
	}

	/** Sleep anytime: beds work at noon; the sleep screen shows the two choices. */
	private static void sleep(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("time set noon");
		context.waitTicks(5);
		check(server.computeOnServer(s -> net.minecraft.world.attribute.BedRule.CAN_SLEEP_WHEN_DARK.canSleep(s.overworld())),
				"beds should work at noon");
		BlockPos bed = server.computeOnServer(s -> player(s).blockPosition().offset(1, 0, 0));
		server.runCommand("setblock " + bed.getX() + " " + bed.getY() + " " + bed.getZ() + " minecraft:red_bed[part=head,facing=east]");
		server.runCommand("gamerule players_sleeping_percentage 0");
		server.runCommand("gamerule advance_time true"); // The test world has the day cycle off.
		server.runOnServer(s -> {
			player(s).startSleeping(bed);
			s.overworld().updateSleepingPlayerList(); // What vanilla does when you click a bed.
		});
		context.waitTicks(10);
		context.takeScreenshot("33-sleep-choice");
		// At noon the default is "until night"; after the sleep the world should be dark.
		context.waitTicks(120);
		String state = server.computeOnServer(s -> "sleeping=" + player(s).isSleeping() + " timer=" + player(s).getSleepTimer()
				+ " dark=" + io.github.sotadevop.sotatweaks.sleep.SleepChoice.isDark(s.overworld()));
		check(state.contains("dark=true"), "sleeping at noon should skip to night: " + state);
		server.runOnServer(s -> player(s).stopSleeping());
		context.setScreen(() -> null);
	}

	private static void openCreativeInventoryTabNextTime() {
		try {
			Field selected = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
			selected.setAccessible(true);
			selected.set(null, BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.INVENTORY));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void useMirror(TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			new ItemStack(MagicMirror.ITEM).use(p.level(), p, InteractionHand.MAIN_HAND);
		});
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static boolean inOverworld(ServerPlayer player) {
		return player.level().dimension().equals(Level.OVERWORLD);
	}

	private static double distanceFrom400(ServerPlayer player) {
		return Math.hypot(player.getX() - 400, player.getZ() - 400);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
