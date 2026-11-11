package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.WardingStoneConfig.Recognition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Warding Stone settings: what gives a camouflaged stone away (engraved mark, rune particles or both). */
public class WardingStoneOptionsScreen extends OptionsScreen {
	public WardingStoneOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.wardingstone");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.WardingStoneConfig config = SotaTweaksConfig.get().wardingStone;
		String key = "sotatweaks.wardingstone.recognition";
		CycleButton<Recognition> button = CycleButton.<Recognition>builder(
						value -> Component.translatable(key + "." + value.name().toLowerCase(Locale.ROOT)), config.recognition)
				.withValues(Recognition.values())
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable(key), (b, value) -> {
					config.recognition = value;
					// The engraved mark is part of the block model: redraw the world so it appears or disappears.
					Minecraft.getInstance().levelRenderer.resetLevelRenderData();
				});
		button.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
		this.addRenderableWidget(button);
		return y + ROW_HEIGHT;
	}
}
