package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.screens.Screen;

/** Shulker Boxes settings: opening without placing, and the contents preview. */
public class ShulkerBoxesOptionsScreen extends OptionsScreen {
	public ShulkerBoxesOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.shulkerboxes");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.ShulkerBoxes config = SotaTweaksConfig.get().shulkerBoxes;
		y = this.toggle(x, y, "sotatweaks.shulkerboxes.open", config.openAnywhere, value -> config.openAnywhere = value);
		return this.toggle(x, y, "sotatweaks.shulkerboxes.preview", config.preview, value -> config.preview = value);
	}
}
