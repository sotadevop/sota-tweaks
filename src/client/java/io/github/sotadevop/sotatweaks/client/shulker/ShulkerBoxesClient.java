package io.github.sotadevop.sotatweaks.client.shulker;

import io.github.sotadevop.sotatweaks.shulker.ShulkerBoxes;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client side of the shulker box tweak: the tooltip grid, and opening a box from the inventory screen. */
public final class ShulkerBoxesClient {
	/** A box opened from the inventory screen leads back there when it is closed, if it opens within this time. */
	private static final long REOPEN_WINDOW_MS = 2000;
	private static long openedFromInventoryAt;

	private ShulkerBoxesClient() {
	}

	public static void register() {
		ClientTooltipComponentCallback.EVENT.register(data -> data instanceof ShulkerBoxes.Preview preview ? new ShulkerPreviewTooltip(preview) : null);
	}

	/** Asks the server to open the box in an inventory slot. */
	public static void openFromInventory(int slot) {
		openedFromInventoryAt = System.currentTimeMillis();
		ClientPlayNetworking.send(new ShulkerBoxes.OpenPayload(slot));
	}

	/** Called when a shulker box screen opens: whether closing it should go back to the inventory. */
	public static boolean takeReturnToInventory() {
		boolean recent = System.currentTimeMillis() - openedFromInventoryAt < REOPEN_WINDOW_MS;
		openedFromInventoryAt = 0;
		return recent;
	}
}
