package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Linked Doors & Gates settings: which blocks link, and the seamless gate look. */
public class LinkedOptionsScreen extends OptionsScreen {
	public LinkedOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.linked");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.LinkedConfig config = SotaTweaksConfig.get().linked;
		y = this.onOff(x, y, "sotatweaks.linked.doors", config.doors, v -> config.doors = v);
		y = this.onOff(x, y, "sotatweaks.linked.gates", config.gates, v -> {
			config.gates = v;
			redraw();
		});
		y = this.onOff(x, y, "sotatweaks.linked.trapdoors", config.trapdoors, v -> config.trapdoors = v);
		return this.onOff(x, y, "sotatweaks.linked.seamless", config.seamless, v -> {
			config.seamless = v;
			redraw();
		});
	}

	/** The seamless look is part of the block model: redraw the world so it appears or disappears. */
	private static void redraw() {
		Minecraft.getInstance().levelRenderer.resetLevelRenderData();
	}
}
