package io.github.sotadevop.sotatweaks.client.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack panel under the survival inventory: 3 rows of 9 slots in a frame of their own.
 *
 * <p>The frame is copied from the active inventory texture (its top edge, the three main inventory
 * rows and its bottom edge), so it looks like the inventory itself, with or without a resource pack.
 */
public final class BackpackPanel {
	/** The survival inventory window. */
	private static final int WINDOW_WIDTH = 176;
	private static final int WINDOW_HEIGHT = 166;
	/** Space between the window and the panel. */
	private static final int GAP = 2;
	private static final int EDGE = 7;
	private static final int SLOT = 18;
	public static final int HEIGHT = EDGE + Backpack.ROWS * SLOT + EDGE;
	/** Panel top, relative to the window's top. */
	public static final int TOP = WINDOW_HEIGHT + GAP;

	/** Where the texture pieces come from (inventory.png, 256 grid). */
	private static final int SRC_TOP_EDGE = 0;
	private static final int SRC_ROWS = 83;
	private static final int SRC_BOTTOM_EDGE = 159;
	private static final int TEXTURE_GRID = 256;
	private static final int WHITE = 0xFFFFFFFF;

	private BackpackPanel() {
	}

	/** Whether the local player wears a backpack, so the panel shows. */
	public static boolean shown() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && Backpack.worn(minecraft.player);
	}

	/**
	 * The window top to use: vanilla centers the window alone. With the panel, the window moves up
	 * just enough that the panel fits on the screen too (not at all on tall screens).
	 */
	public static int windowTop(int screenHeight, int vanillaTop) {
		int needed = WINDOW_HEIGHT + GAP + HEIGHT;
		if (vanillaTop + needed <= screenHeight - 2) {
			return vanillaTop;
		}
		return Math.max(0, (screenHeight - needed) / 2);
	}

	/** Places the backpack slots in the panel (they only show while a backpack is worn). */
	public static void place(AbstractContainerMenu menu) {
		int i = 0;
		for (Slot slot : menu.slots) {
			if (slot instanceof BackpackSlot) {
				((SlotAccessor) slot).sotatweaks$setX(8 + SLOT * (i % 9));
				((SlotAccessor) slot).sotatweaks$setY(TOP + EDGE + 1 + SLOT * (i / 9));
				i++;
			}
		}
	}

	public static void draw(GuiGraphicsExtractor graphics, int left, int top) {
		int y = top + TOP;
		blit(graphics, left, y, SRC_TOP_EDGE, EDGE);
		blit(graphics, left, y + EDGE, SRC_ROWS, Backpack.ROWS * SLOT);
		blit(graphics, left, y + EDGE + Backpack.ROWS * SLOT, SRC_BOTTOM_EDGE, EDGE);
	}

	private static void blit(GuiGraphicsExtractor graphics, int x, int y, int srcY, int height) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, EquipmentSlotsClient.INVENTORY_TEXTURE, x, y, 0, srcY,
				WINDOW_WIDTH, height, TEXTURE_GRID, TEXTURE_GRID, WHITE);
	}

	/** Whether a mouse position (relative to the window) is on the panel. */
	public static boolean isOver(double x, double y) {
		return shown() && x >= 0 && x < WINDOW_WIDTH && y >= TOP && y < TOP + HEIGHT;
	}
}
