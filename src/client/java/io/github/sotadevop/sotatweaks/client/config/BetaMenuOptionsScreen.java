package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Beta Menu settings: which dirt texture the menu background uses. */
public class BetaMenuOptionsScreen extends OptionsScreen {
	public BetaMenuOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.betamenu");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.BetaMenu config = SotaTweaksConfig.get().betaMenu;
		this.addRenderableWidget(CycleButton.booleanBuilder(
						Component.translatable("sotatweaks.betamenu.dirt.beta"),
						Component.translatable("sotatweaks.betamenu.dirt.pack"),
						config.betaDirt)
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable("sotatweaks.betamenu.dirt"),
						(button, value) -> config.betaDirt = value));
		return y + ROW_HEIGHT;
	}
}
