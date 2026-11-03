package io.github.sotadevop.sotatweaks.client.enchanting;

import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import io.github.sotadevop.sotatweaks.equipment.ExtraInventorySlot;
import io.github.sotadevop.sotatweaks.equipment.WornArmorSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The enchanting table's panel on the left of the window: the player's character in the middle,
 * the four armor slots on its left and the equipment slots (headgear, elytra, totem, light) on its
 * right, like in the inventory. Drawn in the skin of the active GUI (vanilla or resource pack).
 * Coordinates are relative to the window's top left corner.
 */
public final class EquipmentPanel {
	private static final int PADDING = 7;
	private static final int SLOT = Skin.SLOT;
	private static final int GAP = 2;
	private static final int CHARACTER_WIDTH = 50;
	private static final int CHARACTER_HEIGHT = 4 * SLOT;
	public static final int WIDTH = 2 * PADDING + 2 * SLOT + 2 * GAP + CHARACTER_WIDTH;
	public static final int HEIGHT = 2 * PADDING + CHARACTER_HEIGHT;
	/** The panel's left edge relative to the window (a pixel of overlap joins it to the window). */
	public static final int X = -WIDTH + 1;
	private static final int Y = 0;

	private EquipmentPanel() {
	}

	/** Puts the panel's slots in place. Called every frame. */
	public static void place(AbstractContainerMenu menu) {
		int armor = 0;
		int extra = 0;
		for (Slot slot : menu.slots) {
			if (slot instanceof WornArmorSlot) {
				move(slot, X + PADDING + 1, Y + PADDING + 1 + SLOT * armor++);
			} else if (slot instanceof ExtraInventorySlot) {
				move(slot, X + PADDING + SLOT + GAP + CHARACTER_WIDTH + GAP + 1, Y + PADDING + 1 + SLOT * extra++);
			}
		}
	}

	private static void move(Slot slot, int x, int y) {
		((SlotAccessor) slot).sotatweaks$setX(x);
		((SlotAccessor) slot).sotatweaks$setY(y);
	}

	/** Draws the panel, the slot frames and the character (with the window's corner at left, top). */
	public static void draw(GuiGraphicsExtractor graphics, AbstractContainerMenu menu, int left, int top, int mouseX, int mouseY) {
		Skin skin = Skin.get();
		skin.window(graphics, left + X, top + Y, WIDTH, HEIGHT);
		for (Slot slot : menu.slots) {
			if ((slot instanceof WornArmorSlot || slot instanceof ExtraInventorySlot) && slot.isActive()) {
				skin.slot(graphics, left + slot.x - 1, top + slot.y - 1);
			}
		}
		int x = left + X + PADDING + SLOT + GAP;
		int y = top + Y + PADDING;
		skin.inset(graphics, x, y, CHARACTER_WIDTH, CHARACTER_HEIGHT);
		graphics.fill(x + 1, y + 1, x + CHARACTER_WIDTH - 1, y + CHARACTER_HEIGHT - 1, 0xFF000000);
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x + 1, y + 1, x + CHARACTER_WIDTH - 1, y + CHARACTER_HEIGHT - 1,
					30, 0.0625f, mouseX, mouseY, minecraft.player);
		}
	}

	/** Whether a point relative to the window is on the panel. */
	public static boolean isOver(double x, double y) {
		return x >= X && x < X + WIDTH && y >= Y && y < Y + HEIGHT;
	}
}
