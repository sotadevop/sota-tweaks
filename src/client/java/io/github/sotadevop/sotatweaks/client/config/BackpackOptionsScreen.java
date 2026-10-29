package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Backpack settings: whether picked-up items go into the backpack when the inventory is full. */
public class BackpackOptionsScreen extends OptionsScreen {
	public BackpackOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.backpack");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.Backpack config = SotaTweaksConfig.get().backpack;
		String key = "sotatweaks.backpack.pickup";
		CycleButton<Boolean> button = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, config.autoPickup)
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable(key), (b, v) -> config.autoPickup = v);
		button.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
		this.addRenderableWidget(button);
		y += ROW_HEIGHT;
		this.addRenderableWidget(CycleButton.<SotaTweaksConfig.Backpack.Position>builder(
						position -> Component.translatable("sotatweaks.backpack.position." + position.name().toLowerCase(Locale.ROOT)),
						config.position)
				.withValues(SotaTweaksConfig.Backpack.Position.values())
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable("sotatweaks.backpack.position"),
						(b, value) -> config.position = value));
		return y + ROW_HEIGHT;
	}
}
