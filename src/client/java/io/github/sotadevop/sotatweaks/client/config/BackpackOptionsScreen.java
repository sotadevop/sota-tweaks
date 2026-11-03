package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;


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
		return y + ROW_HEIGHT;
	}
}
