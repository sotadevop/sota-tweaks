package io.github.sotadevop.sotatweaks.test;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.config.BetaMenuOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.NoDurabilityOptionsScreen;
import io.github.sotadevop.sotatweaks.client.config.SotaTweaksScreen;
import io.github.sotadevop.sotatweaks.magicmirror.MagicMirror;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;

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

		context.setScreen(() -> new NoDurabilityOptionsScreen(new SotaTweaksScreen(new TitleScreen())));
		context.waitTicks(5);
		context.takeScreenshot("06-settings-no-durability");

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
