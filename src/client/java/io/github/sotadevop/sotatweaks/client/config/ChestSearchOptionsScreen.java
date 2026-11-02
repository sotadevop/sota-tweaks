package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.screens.Screen;

/** Chest Search settings: what counts as a match, and whether the text is kept between chests. */
public class ChestSearchOptionsScreen extends OptionsScreen {
	public ChestSearchOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.chestsearch");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.ChestSearch config = SotaTweaksConfig.get().chestSearch;
		y = this.toggle(x, y, "sotatweaks.chestsearch.enchantments", config.matchEnchantments, value -> config.matchEnchantments = value);
		y = this.toggle(x, y, "sotatweaks.chestsearch.inside", config.searchInside, value -> config.searchInside = value);
		y = this.toggle(x, y, "sotatweaks.chestsearch.remember", config.remember, value -> config.remember = value);
		return y;
	}
}
