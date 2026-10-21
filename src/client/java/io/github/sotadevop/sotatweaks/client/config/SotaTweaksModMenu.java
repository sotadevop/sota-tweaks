package io.github.sotadevop.sotatweaks.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu integration: the "Configure" button in the mod list opens the settings screen.
 * Only loaded when Mod Menu is installed; without it the mod uses the saved or default settings.
 */
public class SotaTweaksModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return SotaTweaksScreen::new;
	}
}
