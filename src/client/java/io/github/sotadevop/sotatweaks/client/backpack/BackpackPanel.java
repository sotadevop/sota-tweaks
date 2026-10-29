package io.github.sotadevop.sotatweaks.client.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.client.gui.FramedPanel;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack's 27 slots in the survival inventory, chests, barrels, the ender chest and shulker
 * boxes.
 *
 * <p>Below (where there is room): the inventory simply gets three more rows. They come right under
 * its three main rows, and the hotbar moves down, so it stays the bottom row. On the right (the
 * default, and on small screens): a 3-wide strip labelled "Backpack" attached to the window's side.
 *
 * <p>Every piece is copied from the screen's own texture (its slot rows, the band above the hotbar,
 * the hotbar row and its bottom edge), so the backpack matches the window, including with resource
 * packs.
 */
public final class BackpackPanel {
	/**
	 * Where a screen's texture has the parts the panel is made of: the player's three main rows, the
	 * plain band between them and the hotbar (the hotbar row follows it), and the bottom edge.
	 */
	public record Spec(Identifier texture, int rowsSrc, int plainSrc, int bottomSrc) {
	}

	private static final Spec INVENTORY = new Spec(Identifier.withDefaultNamespace("textures/gui/container/inventory.png"), 83, 137, 159);
	private static final Spec SHULKER = new Spec(Identifier.withDefaultNamespace("textures/gui/container/shulker_box.png"), 83, 137, 159);
	private static final Spec CHEST = new Spec(Identifier.withDefaultNamespace("textures/gui/container/generic_54.png"), 139, 193, 215);

	private static final int EDGE = FramedPanel.EDGE;
	private static final int SLOT = FramedPanel.SLOT;
	private static final int PLAIN = 4;
	private static final int ROWS = Backpack.ROWS;
	private static final int COLUMNS = 9;
	/** Inventory slots 0 to 8 are the hotbar; 9 is the first of the main rows. */
	private static final int HOTBAR = 9;
	/** Vanilla's distance from the first main row to the hotbar (84 to 142). */
	private static final int HOTBAR_GAP = 3 * SLOT + PLAIN;
	/** How much taller the window gets below: three rows; the hotbar and bottom edge move down. */
	public static final int EXTRA_HEIGHT = ROWS * SLOT;
	/** The side strip: edge, label, 9 rows of 3, edge. */
	private static final int SIDE_LABEL = 11;
	private static final int SIDE_WIDTH = FramedPanel.width(ROWS);
	private static final int SIDE_HEIGHT = EDGE + SIDE_LABEL + COLUMNS * SLOT + EDGE;
	private static final int MARGIN = 2;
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

	/** The first slot of the player's main rows (inventory slot 9): its position anchors everything. */
	private static Slot firstMainSlot(AbstractContainerMenu menu) {
		for (Slot slot : menu.slots) {
			if (slot.container instanceof Inventory && slot.getContainerSlot() == HOTBAR) {
				return slot;
			}
		}
		return null;
	}

	/** Left of the side strip relative to the window: right of it, or left if the right has no room. */
	private static int sideLeft(int screenWidth, int left, int imageWidth) {
		boolean right = left + imageWidth + SIDE_WIDTH <= screenWidth - MARGIN || left < SIDE_WIDTH;
		return right ? imageWidth : -SIDE_WIDTH;
	}

	/**
	 * Places the backpack slots and the hotbar for the current shape. Called every frame. The
	 * survival inventory's menu stays the same while playing, so the hotbar is put back when the
	 * backpack is not below.
	 */
	public static void place(AbstractContainerMenu menu, boolean below, int screenWidth, int left, int imageWidth) {
		Slot first = firstMainSlot(menu);
		if (first == null) {
			return;
		}
		int shift = below ? EXTRA_HEIGHT : 0;
		int i = 0;
		for (Slot slot : menu.slots) {
			if (slot instanceof BackpackSlot) {
				int x;
				int y;
				if (below) {
					x = first.x + SLOT * (i % COLUMNS);
					y = first.y + 3 * SLOT + SLOT * (i / COLUMNS);
				} else {
					x = sideLeft(screenWidth, left, imageWidth) + EDGE + 1 + SLOT * (i % ROWS);
					y = EDGE + SIDE_LABEL + 1 + SLOT * (i / ROWS);
				}
				((SlotAccessor) slot).sotatweaks$setX(x);
				((SlotAccessor) slot).sotatweaks$setY(y);
				i++;
			} else if (slot.container instanceof Inventory && slot.getContainerSlot() < HOTBAR) {
				((SlotAccessor) slot).sotatweaks$setY(first.y + HOTBAR_GAP + shift);
			}
		}
	}

	public static void draw(GuiGraphicsExtractor graphics, Spec spec, AbstractContainerMenu menu, boolean below,
			int screenWidth, int left, int top, int imageWidth) {
		if (below) {
			Slot first = firstMainSlot(menu);
			if (first == null) {
				return;
			}
			int width = FramedPanel.width(COLUMNS);
			int y = top + first.y - 1 + 3 * SLOT;
			FramedPanel.blit(graphics, spec.texture(), left, y, 0, spec.rowsSrc(), width, ROWS * SLOT);
			y += ROWS * SLOT;
			FramedPanel.blit(graphics, spec.texture(), left, y, 0, spec.plainSrc(), width, PLAIN + SLOT);
			y += PLAIN + SLOT;
			FramedPanel.blit(graphics, spec.texture(), left, y, 0, spec.bottomSrc(), width, EDGE);
			return;
		}
		int x = left + sideLeft(screenWidth, left, imageWidth);
		int inner = ROWS * SLOT;
		FramedPanel.topEdge(graphics, spec.texture(), x, top, inner);
		int y = top + EDGE;
		for (int d = 0; d < SIDE_LABEL; d += PLAIN) {
			FramedPanel.band(graphics, spec.texture(), x, y + d, spec.plainSrc(), Math.min(PLAIN, SIDE_LABEL - d), inner);
		}
		graphics.text(Minecraft.getInstance().font, LABEL, x + EDGE + 1, y + 1, LABEL_COLOR, false);
		y += SIDE_LABEL;
		for (int r = 0; r < COLUMNS; r++) {
			FramedPanel.band(graphics, spec.texture(), x, y + r * SLOT, spec.rowsSrc(), SLOT, inner);
		}
		FramedPanel.band(graphics, spec.texture(), x, y + COLUMNS * SLOT, spec.bottomSrc(), EDGE, inner);
	}

	/** Whether a mouse position (relative to the window) is on the side strip. */
	public static boolean isOverSide(int screenWidth, int left, int imageWidth, double x, double y) {
		int sx = sideLeft(screenWidth, left, imageWidth);
		return shown() && x >= sx && x < sx + SIDE_WIDTH && y >= 0 && y < SIDE_HEIGHT;
	}
}
