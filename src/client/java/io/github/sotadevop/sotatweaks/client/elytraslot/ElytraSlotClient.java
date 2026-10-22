package io.github.sotadevop.sotatweaks.client.elytraslot;

import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlotContainer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Elytra Slot, client side: what the renderers and screens share. */
public final class ElytraSlotClient {
	/**
	 * The elytra slot's item, copied into a player's render state each frame, so the wings layer can
	 * draw it. Empty when nothing should be drawn.
	 */
	public static final RenderStateDataKey<ItemStack> WINGS = RenderStateDataKey.create(() -> "sotatweaks:elytra_slot_wings");

	/** Vanilla slot frame colors: dark top-left edge, light bottom-right edge, gray inside. */
	private static final int FRAME_DARK = 0xFF373737;
	private static final int FRAME_LIGHT = 0xFFFFFFFF;
	private static final int FRAME_FILL = 0xFF8B8B8B;

	private ElytraSlotClient() {
	}

	/** The stack whose wings should be drawn on this player, or EMPTY. */
	public static ItemStack wingsFor(Player player) {
		return ElytraSlot.enabled() ? ElytraSlot.get(player) : ItemStack.EMPTY;
	}

	/** The menu's elytra slot if it is currently shown, else null. */
	public static Slot activeSlot(AbstractContainerMenu menu) {
		for (int i = menu.slots.size() - 1; i >= 0; i--) {
			Slot slot = menu.slots.get(i);
			// In survival this is the ElytraInventorySlot; in creative a vanilla wrapper around it.
			if (slot.container instanceof ElytraSlotContainer) {
				return slot.isActive() ? slot : null;
			}
		}
		return null;
	}

	/**
	 * Draws an empty slot frame like the ones printed on the inventory texture, which has no frame
	 * at this position. x and y are where the item goes (the frame is one pixel larger on each side).
	 */
	public static void drawSlotFrame(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.fill(x - 1, y - 1, x + 17, y + 17, FRAME_FILL);
		graphics.fill(x - 1, y - 1, x + 16, y, FRAME_DARK);
		graphics.fill(x - 1, y - 1, x, y + 16, FRAME_DARK);
		graphics.fill(x, y + 16, x + 17, y + 17, FRAME_LIGHT);
		graphics.fill(x + 16, y, x + 17, y + 17, FRAME_LIGHT);
	}
}
