package io.github.sotadevop.sotatweaks.client.torchkey;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.torchkey.PlaceTorchPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Torch Key, client side: the key (unbound until set in Controls, so it never clashes with another
 * key by default) and sending the press to the server, which does the placing.
 */
public final class TorchKeyClient {
	private static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "sotatweaks"));
	public static final KeyMapping PLACE_TORCH = new KeyMapping("key.sotatweaks.place_torch",
			InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY);

	private TorchKeyClient() {
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(PLACE_TORCH);
		ClientTickEvents.END_CLIENT_TICK.register(TorchKeyClient::tick);
	}

	private static void tick(Minecraft minecraft) {
		// consumeClick counts presses, so holding the key places one torch, not one per tick.
		while (PLACE_TORCH.consumeClick()) {
			if (SotaTweaksConfig.get().torchKey.enabled && minecraft.player != null && minecraft.screen == null
					&& ClientPlayNetworking.canSend(PlaceTorchPayload.TYPE)) {
				ClientPlayNetworking.send(new PlaceTorchPayload());
			}
		}
	}
}
