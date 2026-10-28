package io.github.sotadevop.sotatweaks.client;

import io.github.sotadevop.sotatweaks.client.equipment.AppearanceClient;
import io.github.sotadevop.sotatweaks.client.torchkey.TorchKeyClient;
import net.fabricmc.api.ClientModInitializer;

/** Client entry point: things only a client has, like key mappings. */
public class SotaTweaksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		TorchKeyClient.register();
		AppearanceClient.register();
	}
}
