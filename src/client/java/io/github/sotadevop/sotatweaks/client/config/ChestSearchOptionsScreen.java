package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Chest Search settings: what counts as a match, and whether the text is kept between chests. */
public class ChestSearchOptionsScreen extends OptionsScreen {
	public ChestSearchOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.chestsearch");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.ChestSearch config = SotaTweaksConfig.get().chestSearch;
		y = this.toggle(x, y, "enchantments", config.matchEnchantments, value -> config.matchEnchantments = value);
		y = this.toggle(x, y, "inside", config.searchInside, value -> config.searchInside = value);
		y = this.toggle(x, y, "remember", config.remember, value -> config.remember = value);
		return y;
	}

	private int toggle(int x, int y, String option, boolean value, Consumer<Boolean> set) {
		String key = "sotatweaks.chestsearch." + option;
		CycleButton<Boolean> button = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, value)
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable(key), (b, v) -> set.accept(v));
		button.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
		this.addRenderableWidget(button);
		return y + ROW_HEIGHT;
	}
}
