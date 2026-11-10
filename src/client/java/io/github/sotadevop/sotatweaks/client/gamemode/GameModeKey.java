package io.github.sotadevop.sotatweaks.client.gamemode;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.torchkey.TorchKeyClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.GameModeCommand;

/**
 * Game Mode Key: vanilla's game mode switcher (F3 + F4) on one key. The first press opens the
 * switcher with the previous game mode selected, like vanilla; each further press selects the
 * next one; one second after the last press it switches. Esc cancels, a click switches right
 * away. The switch itself is vanilla's, with vanilla's permission check (cheats or operator).
 * Unbound until set in Controls or next to the switch in the settings.
 */
public final class GameModeKey {
	public static final KeyMapping KEY = new KeyMapping("key.sotatweaks.game_mode",
			InputConstants.UNKNOWN.getValue(), TorchKeyClient.CATEGORY);
	/** Ticks without a press before the selected mode is applied. */
	public static final int APPLY_DELAY = 20;

	/** The switcher that this key opened (null otherwise), and ticks since the last press. */
	private static GameModeSwitcherScreen opened;
	private static int idle;

	private GameModeKey() {
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(KEY);
		ClientTickEvents.END_CLIENT_TICK.register(GameModeKey::tick);
	}

	private static void tick(Minecraft minecraft) {
		while (KEY.consumeClick()) {
			if (!SotaTweaksConfig.get().gameModeKey.enabled || minecraft.player == null || minecraft.gui.screen() != null) {
				continue;
			}
			if (!GameModeCommand.PERMISSION_CHECK.check(minecraft.player.permissions())) {
				minecraft.gui.setOverlayMessage(Component.translatable("debug.gamemodes.error"), false);
				continue;
			}
			GameModeSwitcherScreen screen = new GameModeSwitcherScreen();
			minecraft.gui.setScreen(screen);
			opened = screen;
			idle = 0;
		}
		if (opened == null) {
			return;
		}
		if (minecraft.gui.screen() != opened) {
			opened = null; // closed by Esc, a click or anything else
			return;
		}
		if (++idle >= APPLY_DELAY) {
			GameModeSwitcherScreen screen = opened;
			opened = null;
			((SwitcherAccess) screen).sotatweaks$switchToHovered();
			minecraft.gui.setScreen(null);
		}
	}

	/** A press of this key while the switcher is open: next mode, timer starts again. */
	public static boolean pressedInSwitcher(GameModeSwitcherScreen screen) {
		if (screen == opened) {
			idle = 0;
		}
		return SotaTweaksConfig.get().gameModeKey.enabled;
	}

	/** Implemented by the switcher (mixin). */
	public interface SwitcherAccess {
		void sotatweaks$switchToHovered();
	}
}
