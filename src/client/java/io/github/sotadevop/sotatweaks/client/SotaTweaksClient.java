package io.github.sotadevop.sotatweaks.client;

import io.github.sotadevop.sotatweaks.client.equipment.AppearanceClient;
import io.github.sotadevop.sotatweaks.client.torchkey.TorchKeyClient;
import net.fabricmc.api.ClientModInitializer;

/** Client entry point: things only a client has, like key mappings. */
public class SotaTweaksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		io.github.sotadevop.sotatweaks.client.compat.CompatCheck.run();
		TorchKeyClient.register();
		io.github.sotadevop.sotatweaks.client.gamemode.GameModeKey.register();
		AppearanceClient.register();
		io.github.sotadevop.sotatweaks.travel.DimensionGlobeItem.openScreen = io.github.sotadevop.sotatweaks.client.travel.GlobeScreen::open;
		io.github.sotadevop.sotatweaks.whistle.WhistleItem.openScreen = io.github.sotadevop.sotatweaks.client.whistle.WhistleScreen::open;
		io.github.sotadevop.sotatweaks.client.whistle.WhistleScreen.register();
		io.github.sotadevop.sotatweaks.client.mapwall.MapWallScreen.register();
		io.github.sotadevop.sotatweaks.client.warding.WardingClient.register();
		io.github.sotadevop.sotatweaks.client.linked.LinkedClient.register();
	}
}
