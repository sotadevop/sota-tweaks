package io.github.sotadevop.sotatweaks.client.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack's 27 slots in the survival inventory, chests, barrels, the ender chest and shulker
 * boxes.
 *
 * <p>Where there is room, the window simply grows downwards: under the player's inventory comes a
 * band labelled "Backpack" (like a chest's "Inventory" label) and three more rows, so it reads as
 * one window with a backpack section. On small screens the rows go in a 3-wide strip attached to
 * the window's side instead.
 *
 * <p>Every piece is copied from the screen's own texture (its plain background, its slot rows and
 * its bottom edge), so the backpack section matches the window, including with resource packs.
 */
public final class BackpackPanel {
	/**
	 * Where a screen's texture has the parts the panel is made of: a band of three slot rows, a plain
	 * band (between main rows and hotbar), and the bottom edge.
	 */
	public record Spec(Identifier texture, int rowsSrc, int plainSrc, int bottomSrc) {
	}

	private static final Spec INVENTORY = new Spec(Identifier.withDefaultNamespace("textures/gui/container/inventory.png"), 83, 137, 159);
	private static final Spec SHULKER = new Spec(Identifier.withDefaultNamespace("textures/gui/container/shulker_box.png"), 83, 137, 159);
	private static final Spec CHEST = new Spec(Identifier.withDefaultNamespace("textures/gui/container/generic_54.png"), 139, 193, 215);

	private static final int WIDTH = 176;
	private static final int EDGE = 7;
	private static final int SLOT = 18;
	private static final int PLAIN = 4;
	private static final int RIGHT_EDGE_SRC = WIDTH - EDGE;
	private static final int ROWS = Backpack.ROWS;
	private static final int COLUMNS = 9;
	/** The labelled band between the window's own rows and the backpack rows. */
	private static final int LABEL_BAND = 13;
	/** How much taller the window gets: label band + rows (the bottom edge moves down). */
	public static final int EXTRA_HEIGHT = LABEL_BAND + ROWS * SLOT;
	/** The side strip: edge, label, 9 rows of 3, edge. */
	private static final int SIDE_LABEL = 11;
	private static final int SIDE_WIDTH = EDGE + ROWS * SLOT + EDGE;
	private static final int SIDE_HEIGHT = EDGE + SIDE_LABEL + COLUMNS * SLOT + EDGE;
	private static final int MARGIN = 2;
	private static final int TEXTURE_GRID = 256;
	private static final int WHITE = 0xFFFFFFFF;
	/** Vanilla's label color (the "Inventory" label in chests). */
	private static final int LABEL_COLOR = 0xFF404040;
	private static final Component LABEL = Component.translatable("item.sotatweaks.backpack");

	private BackpackPanel() {
	}

	/** The screens that show the backpack, or null. */
	public static Spec specFor(Screen screen) {
		if (screen instanceof InventoryScreen) {
			return INVENTORY;
		}
		if (screen instanceof ShulkerBoxScreen) {
			return SHULKER;
		}
		return screen instanceof ContainerScreen ? CHEST : null;
	}

	/** Whether the local player wears a backpack, so the panel shows. */
	public static boolean shown() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && Backpack.worn(minecraft.player);
	}

	/** Whether the grown window (plus room above it) fits on the screen. */
	public static boolean fitsBelow(int screenHeight, int baseHeight, int roomAbove) {
		return roomAbove + baseHeight + EXTRA_HEIGHT + 2 * MARGIN <= screenHeight;
	}

	/** Top of the backpack section, relative to the window: it replaces the window's bottom edge. */
	private static int belowTop(int baseHeight) {
		return baseHeight - EDGE;
	}

	/** Left of the side strip relative to the window: right of it, or left if the right has no room. */
	private static int sideLeft(int screenWidth, int left, int imageWidth) {
		boolean right = left + imageWidth + SIDE_WIDTH <= screenWidth - MARGIN || left < SIDE_WIDTH;
		return right ? imageWidth : -SIDE_WIDTH;
	}

	/** Places the backpack slots for the current shape. Called every frame. */
	public static void place(AbstractContainerMenu menu, boolean below, int screenWidth, int left, int imageWidth, int baseHeight) {
		int x0;
		int y0;
		int columns;
		if (below) {
			x0 = EDGE + 1;
			y0 = belowTop(baseHeight) + LABEL_BAND + 1;
			columns = COLUMNS;
		} else {
			x0 = sideLeft(screenWidth, left, imageWidth) + EDGE + 1;
			y0 = EDGE + SIDE_LABEL + 1;
			columns = ROWS;
		}
		int i = 0;
		for (Slot slot : menu.slots) {
			if (slot instanceof BackpackSlot) {
				((SlotAccessor) slot).sotatweaks$setX(x0 + SLOT * (i % columns));
				((SlotAccessor) slot).sotatweaks$setY(y0 + SLOT * (i / columns));
				i++;
			}
		}
	}

	public static void draw(GuiGraphicsExtractor graphics, Spec spec, boolean below, int screenWidth,
			int left, int top, int imageWidth, int baseHeight) {
		if (below) {
			int y = top + belowTop(baseHeight);
			plainBand(graphics, spec, left, y, WIDTH, LABEL_BAND);
			label(graphics, left + EDGE + 1, y + 4);
			blit(graphics, spec, left, y + LABEL_BAND, 0, spec.rowsSrc(), WIDTH, ROWS * SLOT);
			blit(graphics, spec, left, y + LABEL_BAND + ROWS * SLOT, 0, spec.bottomSrc(), WIDTH, EDGE);
			return;
		}
		int x = left + sideLeft(screenWidth, left, imageWidth);
		int inner = ROWS * SLOT;
		narrow(graphics, spec, x, top, 0, EDGE, inner);
		int y = top + EDGE;
		for (int d = 0; d < SIDE_LABEL; d += PLAIN) {
			narrow(graphics, spec, x, y + d, spec.plainSrc(), Math.min(PLAIN, SIDE_LABEL - d), inner);
		}
		label(graphics, x + EDGE + 1, y + 1);
		y += SIDE_LABEL;
		for (int r = 0; r < COLUMNS; r++) {
			narrow(graphics, spec, x, y + r * SLOT, spec.rowsSrc(), SLOT, inner);
		}
		narrow(graphics, spec, x, y + COLUMNS * SLOT, spec.bottomSrc(), EDGE, inner);
	}

	private static void label(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.text(Minecraft.getInstance().font, LABEL, x, y, LABEL_COLOR, false);
	}

	/** The texture's plain band (4 pixels), repeated to the wanted height. */
	private static void plainBand(GuiGraphicsExtractor graphics, Spec spec, int x, int y, int width, int height) {
		for (int d = 0; d < height; d += PLAIN) {
			blit(graphics, spec, x, y + d, 0, spec.plainSrc(), width, Math.min(PLAIN, height - d));
		}
	}

	/** A band narrowed to a 3-slot width: its left part plus its right edge. */
	private static void narrow(GuiGraphicsExtractor graphics, Spec spec, int x, int y, int srcY, int height, int inner) {
		blit(graphics, spec, x, y, 0, srcY, EDGE + inner, height);
		blit(graphics, spec, x + EDGE + inner, y, RIGHT_EDGE_SRC, srcY, EDGE, height);
	}

	private static void blit(GuiGraphicsExtractor graphics, Spec spec, int x, int y, int u, int v, int width, int height) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, spec.texture(), x, y, u, v, width, height, TEXTURE_GRID, TEXTURE_GRID, WHITE);
	}

	/** Whether a mouse position (relative to the window) is on the side strip. */
	public static boolean isOverSide(int screenWidth, int left, int imageWidth, double x, double y) {
		int sx = sideLeft(screenWidth, left, imageWidth);
		return shown() && x >= sx && x < sx + SIDE_WIDTH && y >= 0 && y < SIDE_HEIGHT;
	}
}
