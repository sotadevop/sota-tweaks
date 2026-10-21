package io.github.sotadevop.sotatweaks;

import io.github.sotadevop.sotatweaks.magicmirror.MagicMirror;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry point on both sides. The gameplay tweaks (durability, hunger, keep inventory, Magic Mirror)
 * are applied by the server; in singleplayer that is the integrated server inside the client.
 */
public class SotaTweaks implements ModInitializer {
	public static final String MOD_ID = "sotatweaks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SotaTweaksConfig.load();
		MagicMirror.register();
		LOGGER.info("Sota Tweaks loaded");
	}
}
