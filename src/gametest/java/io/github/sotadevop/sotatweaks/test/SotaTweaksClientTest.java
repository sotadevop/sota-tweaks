package io.github.sotadevop.sotatweaks.test;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.config.BetaMenuOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.HungerOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.SotaTweaksScreen;
import io.github.sotadevop.sotatweaks.client.elytraslot.ElytraSlotClient;
import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
import io.github.sotadevop.sotatweaks.magicmirror.MagicMirror;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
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
			elytraSlot(context, server);
		}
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

		context.setScreen(() -> new SotaTweaksScreen(new TitleScreen()));
		context.waitTicks(5);
		context.takeScreenshot("04-settings");

		context.setScreen(() -> new BetaMenuOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("05-settings-beta-menu");

		context.setScreen(() -> new HungerOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06-settings-hunger");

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
	 * Right-clicks an elytra while wearing a chestplate, checks it lands in the elytra slot, glides
	 * with both, checks wear and death drops, and takes screenshots of the inventory and the wings.
	 */
	private static void elytraSlot(ClientGameTestContext context, TestServerContext server) {
		// The mirror test leaves the player high in the air; the mirror brings them safely to spawn.
		useMirror(server);
		context.waitTicks(20);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ELYTRA));
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(10);
		check(server.computeOnServer(s -> ElytraSlot.get(player(s)).is(Items.ELYTRA)), "right-click should put the elytra into the elytra slot");
		check(server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE)), "the chestplate should stay on");
		check(server.computeOnServer(s -> player(s).getMainHandItem().isEmpty()), "the elytra should leave the hand");
		check(context.computeOnClient(mc -> ElytraSlot.get(mc.player).is(Items.ELYTRA)), "the client should receive the elytra slot");

		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.takeScreenshot("13-inventory-elytra-slot");
		server.runCommand("gamemode creative @a");
		context.waitTicks(10);
		openCreativeInventoryTabNextTime();
		context.setScreen(() -> new CreativeModeInventoryScreen(Minecraft.getInstance().player,
				Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(10);
		context.takeScreenshot("14-creative-elytra-slot");
		context.setScreen(() -> null);
		server.runCommand("gamemode survival @a");
		int slotY = context.computeOnClient(mc -> mc.player.inventoryMenu.slots.getLast().y);
		check(slotY == ElytraSlotClient.NEXT_TO_OFFHAND_Y, "with vanilla textures the slot should sit above the offhand, y: " + slotY);

		withResourcePack(context, server);

		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("15-chestplate-and-wings");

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
			int elytraDamage = server.computeOnServer(s -> ElytraSlot.get(player(s)).getDamageValue());
			int chestDamage = server.computeOnServer(s -> player(s).getItemBySlot(EquipmentSlot.CHEST).getDamageValue());
			check(elytraDamage > 0, "gliding should wear the elytra in the slot, damage: " + elytraDamage);
			check(chestDamage == 0, "gliding should not wear the chestplate, damage: " + chestDamage);
		} finally {
			SotaTweaksConfig.get().noDurability.enabled = true;
		}
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

		// Without keep inventory, the elytra drops on death like everything else.
		server.runCommand("tp @a 0 120 0");
		SotaTweaksConfig.get().keepInventory.enabled = false;
		try {
			server.runCommand("kill @a");
			context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying());
			context.waitTicks(10);
			int dropped = server.computeOnServer(s -> s.overworld().getEntities(EntityTypes.ITEM, item -> item.getItem().is(Items.ELYTRA)).size());
			context.runOnClient(mc -> mc.player.respawn());
			server.waitFor(s -> player(s).isAlive());
			context.waitFor(mc -> mc.player != null && mc.player.isAlive());
			context.setScreen(() -> null);
			context.waitTicks(10);
			check(dropped == 1, "the elytra should drop on death, dropped: " + dropped);
			check(server.computeOnServer(s -> ElytraSlot.get(player(s)).isEmpty()), "the elytra slot should be empty after dying");
		} finally {
			SotaTweaksConfig.get().keepInventory.enabled = true;
		}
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

		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(10);
		context.takeScreenshot("17-inventory-resource-pack");
		server.runCommand("gamemode creative @a");
		context.waitTicks(10);
		openCreativeInventoryTabNextTime();
		context.setScreen(() -> new CreativeModeInventoryScreen(Minecraft.getInstance().player,
				Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(10);
		context.takeScreenshot("18-creative-resource-pack");
		context.setScreen(() -> null);
		server.runCommand("gamemode survival @a");
		int slotY = context.computeOnClient(mc -> mc.player.inventoryMenu.slots.getLast().y);
		check(slotY == ElytraSlotClient.ABOVE_ARMOR_Y, "with the resource pack, Auto should place the slot above the armor, y: " + slotY);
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
		context.waitTicks(100);
		context.waitTicks(20);
	}

	/**
	 * The creative screen opens on the tab that was selected last (a private static field), which is
	 * the first tab in a fresh game. Sets it to the survival inventory tab, where the elytra slot is.
	 */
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
