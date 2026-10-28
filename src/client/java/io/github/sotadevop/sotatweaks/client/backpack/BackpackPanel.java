package io.github.sotadevop.sotatweaks.client.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack panel of the survival inventory, in one of two shapes:
 * <ul>
 * <li>{@link Mode#BELOW}: 3 rows of 9 under the window, like a chest's rows. Used whenever it fits;
 * the window moves up as far as needed (see {@link #windowTop}).</li>
 * <li>{@link Mode#SIDE}: 9 rows of 3 next to the window (right, or left if the right has no room),
 * for small screens where 3 rows don't fit under the window.</li>
 * </ul>
 * The frame is copied from the active inventory texture (edges and slot rows), so it looks like the
 * inventory itself, with or without a resource pack.
 */
public final class BackpackPanel {
	public enum Mode { BELOW, SIDE }

	private static final int WINDOW_WIDTH = 176;
	private static final int WINDOW_HEIGHT = 166;
	private static final int EDGE = 7;
	private static final int SLOT = 18;
	private static final int ROWS = Backpack.ROWS;
	private static final int COLUMNS = 9;
	/** Space between window and panel. Inventory Profiles Next shows its profile bar under the window. */
	private static final int GAP = FabricLoader.getInstance().isModLoaded("inventoryprofilesnext") ? 16 : 2;
	private static final int SIDE_GAP = 2;
	/** Room the equipment slot row above the armor needs, when it is used. */
	private static final int ROW_ABOVE = 21;
	private static final int MARGIN = 2;

	public static final int BELOW_HEIGHT = EDGE + ROWS * SLOT + EDGE;
	private static final int SIDE_WIDTH = EDGE + ROWS * SLOT + EDGE;
	private static final int SIDE_HEIGHT = EDGE + COLUMNS * SLOT + EDGE;

	/** Where the texture pieces come from (inventory.png, 256 grid): edges and the main inventory rows. */
	private static final int SRC_TOP_EDGE = 0;
	private static final int SRC_ROW = 83;
	private static final int SRC_BOTTOM_EDGE = 159;
	private static final int SRC_RIGHT_EDGE = WINDOW_WIDTH - EDGE;
	private static final int TEXTURE_GRID = 256;
	private static final int WHITE = 0xFFFFFFFF;

	/** The panel as last placed, relative to the window. */
	private static Mode mode = Mode.BELOW;
	private static int panelX;
	private static int panelY;

	private BackpackPanel() {
	}

	/** Whether the local player wears a backpack, so the panel shows. */
	public static boolean shown() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && Backpack.worn(minecraft.player);
	}

	private static int roomAbove(AbstractContainerMenu menu) {
		return EquipmentSlotsClient.usesRowAboveArmor(menu) ? ROW_ABOVE : 0;
	}

	/**
	 * The window top to use. Vanilla centers the window alone; with the panel under it, the window
	 * moves up just enough that the panel fits too, while the equipment row above the armor stays
	 * on screen. If the panel can't fit under the window at all, the window stays where it is and
	 * the panel goes to the side.
	 */
	public static int windowTop(AbstractContainerMenu menu, int screenHeight, int vanillaTop) {
		int above = roomAbove(menu);
		int below = GAP + BELOW_HEIGHT;
		if (above + WINDOW_HEIGHT + below > screenHeight - 2 * MARGIN) {
			return vanillaTop;
		}
		int top = Math.min(vanillaTop, screenHeight - MARGIN - WINDOW_HEIGHT - below);
		return Math.max(top, above + MARGIN);
	}

	/**
	 * Picks the shape and side for the window's current position and places the slots. Called every
	 * frame, so it follows the recipe book moving the window and a backpack put on while open.
	 */
	public static void update(AbstractContainerMenu menu, int screenWidth, int screenHeight, int left, int top) {
		if (top + WINDOW_HEIGHT + GAP + BELOW_HEIGHT <= screenHeight - MARGIN) {
			mode = Mode.BELOW;
			panelX = 0;
			panelY = WINDOW_HEIGHT + GAP;
		} else {
			mode = Mode.SIDE;
			boolean right = left + WINDOW_WIDTH + SIDE_GAP + SIDE_WIDTH <= screenWidth - MARGIN || left < SIDE_WIDTH + SIDE_GAP;
			panelX = right ? WINDOW_WIDTH + SIDE_GAP : -SIDE_GAP - SIDE_WIDTH;
			panelY = (WINDOW_HEIGHT - SIDE_HEIGHT) / 2;
		}
		int columns = mode == Mode.BELOW ? COLUMNS : ROWS;
		int i = 0;
		for (Slot slot : menu.slots) {
			if (slot instanceof BackpackSlot) {
				((SlotAccessor) slot).sotatweaks$setX(panelX + EDGE + 1 + SLOT * (i % columns));
				((SlotAccessor) slot).sotatweaks$setY(panelY + EDGE + 1 + SLOT * (i / columns));
				i++;
			}
		}
	}

	public static void draw(GuiGraphicsExtractor graphics, int left, int top) {
		int x = left + panelX;
		int y = top + panelY;
		int rows = mode == Mode.BELOW ? ROWS : COLUMNS;
		int inner = (mode == Mode.BELOW ? COLUMNS : ROWS) * SLOT;
		// Left part of each band (edge + slots) and the right edge, so narrow panels keep both edges.
		band(graphics, x, y, SRC_TOP_EDGE, EDGE, inner);
		for (int r = 0; r < rows; r++) {
			band(graphics, x, y + EDGE + r * SLOT, SRC_ROW, SLOT, inner);
		}
		band(graphics, x, y + EDGE + rows * SLOT, SRC_BOTTOM_EDGE, EDGE, inner);
	}

	private static void band(GuiGraphicsExtractor graphics, int x, int y, int srcY, int height, int inner) {
		blit(graphics, x, y, 0, srcY, EDGE + inner, height);
		blit(graphics, x + EDGE + inner, y, SRC_RIGHT_EDGE, srcY, EDGE, height);
	}

	private static void blit(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, EquipmentSlotsClient.INVENTORY_TEXTURE, x, y, u, v,
				width, height, TEXTURE_GRID, TEXTURE_GRID, WHITE);
	}

	/** Whether a mouse position (relative to the window) is on the panel. */
	public static boolean isOver(double x, double y) {
		int width = mode == Mode.BELOW ? WINDOW_WIDTH : SIDE_WIDTH;
		int height = mode == Mode.BELOW ? BELOW_HEIGHT : SIDE_HEIGHT;
		return shown() && x >= panelX && x < panelX + width && y >= panelY && y < panelY + height;
	}
}
