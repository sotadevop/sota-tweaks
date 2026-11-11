package io.github.sotadevop.sotatweaks;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSort;
import io.github.sotadevop.sotatweaks.companions.Companions;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlots;
import io.github.sotadevop.sotatweaks.equipment.GearVisibility;
import io.github.sotadevop.sotatweaks.magicmirror.MagicMirror;
import io.github.sotadevop.sotatweaks.pearl.PermanentPearl;
import io.github.sotadevop.sotatweaks.torchkey.TorchKey;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry point on both sides. The gameplay tweaks (durability, hunger, equipment slots, keep inventory,
 * Magic Mirror) are applied by the server; in singleplayer that is the integrated server inside the
 * client.
 */
public class SotaTweaks implements ModInitializer {
	public static final String MOD_ID = "sotatweaks";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SotaTweaksConfig.load();
		Backpack.register();
		BackpackSort.register();
		io.github.sotadevop.sotatweaks.sleep.SleepChoice.register();
		io.github.sotadevop.sotatweaks.travel.DimensionGlobe.register();
		io.github.sotadevop.sotatweaks.mapwall.MapWall.register();
		io.github.sotadevop.sotatweaks.whistle.Whistle.register();
		ExtraSlots.register();
		GearVisibility.register();
		MagicMirror.register();
		PermanentPearl.register();
		io.github.sotadevop.sotatweaks.magnet.Magnet.register();
		io.github.sotadevop.sotatweaks.rocket.PermaRocket.register();
		TorchKey.register();
		io.github.sotadevop.sotatweaks.warding.WardingStone.register();
		Companions.register();
		LOGGER.info("Sota Tweaks loaded");
	}
}
