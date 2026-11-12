package io.github.sotadevop.sotatweaks.client.backpack;

import io.github.sotadevop.sotatweaks.backpack.Backpack;
import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack's 27 slots in every screen that shows the player's inventory.
 *
 * <p>On the right (the default): a 3-wide strip labelled "Backpack" attached to the window's side,
 * drawn like a game window (see Skin). Below (setting, where there is room): the inventory simply
 * gets three more rows under its main rows and the hotbar moves down, so it stays the bottom row;
 * those rows are copied from the screen's own texture.
 *
 * <p>A small button sorts the backpack (Inventory Profiles Next leaves it alone): above the strip's
 * top right corner, or beside the rows below.
 */
public final class BackpackPanel {
	/**
	 * Where a screen's texture has the parts the rows below are made of: the player's three main
	 * rows, the plain band between them and the hotbar (the hotbar row follows it), and the bottom
	 * edge.
	 */
	public record Spec(Identifier texture, int rowsSrc, int plainSrc, int bottomSrc) {
	}

	private static final Spec INVENTORY = new Spec(Skin.INVENTORY_TEXTURE, 83, 137, 159);
	private static final Spec SHULKER = new Spec(Identifier.withDefaultNamespace("textures/gui/container/shulker_box.png"), 83, 137, 159);
	private static final Spec CHEST = new Spec(Identifier.withDefaultNamespace("textures/gui/container/generic_54.png"), 139, 193, 215);

	private static final int SLOT = Skin.SLOT;
	private static final int EDGE = Skin.WINDOW.padding();
	private static final int PLAIN = 4;
	private static final int ROWS = Backpack.ROWS;
	private static final int COLUMNS = 9;
	/** Inventory slots 0 to 8 are the hotbar; 9 is the first of the main rows. */
	private static final int HOTBAR = 9;
	/** Vanilla's distance from the first main row to the hotbar (84 to 142). */
	private static final int HOTBAR_GAP = 3 * SLOT + PLAIN;
	/** How much taller the window gets below: three rows; the hotbar and bottom edge move down. */
	public static final int EXTRA_HEIGHT = ROWS * SLOT;
	private static final int WINDOW_WIDTH = 176;
	/** The side strip: edge, title row, 9 rows of 3, edge. */
	private static final int SIDE_LABEL = 11;
	private static final int SIDE_WIDTH = EDGE + ROWS * SLOT + EDGE;
	private static final int SIDE_HEIGHT = EDGE + SIDE_LABEL + COLUMNS * SLOT + EDGE;
	private static final int MARGIN = 2;
	/** Vanilla's label color ("Inventory" in chests); packs that recolor labels recolor it too. */
	private static final int LABEL_COLOR = 0xFF404040;
	private static final Component LABEL = Component.translatable("item.sotatweaks.backpack");

	/** The sort button: a small game button with three bars. */
	private static final int BUTTON = 11;
	private static final Identifier BUTTON_SPRITE = Identifier.withDefaultNamespace("widget/button");
	private static final Identifier BUTTON_HOVER_SPRITE = Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final int ICON_COLOR = 0xFFE0E0E0;
	private static final Component SORT = Component.translatable("sotatweaks.backpack.sort");

	private BackpackPanel() {
	}

	/** The screens that show the backpack (their menu has backpack slots), or null. */
	public static Spec specFor(Screen screen) {
		if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen
				|| container.getMenu().slots.stream().noneMatch(slot -> slot instanceof BackpackSlot)) {
			return null;
		}
		if (screen instanceof ShulkerBoxScreen) {
			return SHULKER;
		}
		return screen instanceof ContainerScreen ? CHEST : INVENTORY;
	}

	/** Whether the local player wears a backpack, so the panel shows. */
	public static boolean shown() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && Backpack.worn(minecraft.player);
	}

	/**
	 * Whether the rows can go below in this screen: the player's inventory sits at the window's
	 * bottom in the usual place (not in wider windows like the villager's), and the taller window
	 * (plus room above it) fits on the screen.
	 */
	public static boolean fitsBelow(AbstractContainerMenu menu, int imageWidth, int imageHeight, int screenHeight, int roomAbove) {
		Slot first = firstMainSlot(menu);
		return first != null && imageWidth == WINDOW_WIDTH && first.x == EDGE + 1
				&& first.y >= imageHeight - 84 && first.y <= imageHeight - 82
				&& roomAbove + imageHeight + EXTRA_HEIGHT + 2 * MARGIN <= screenHeight;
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

	/**
	 * Left of the side strip relative to the window: right of it, or left if the right has no room
	 * or the screen already uses its right side (the enchanting list).
	 */
	private static int sideLeft(int screenWidth, int left, int imageWidth, boolean preferLeft) {
		boolean roomRight = left + imageWidth + SIDE_WIDTH <= screenWidth - MARGIN;
		// preferLeft is the enchanting table, which has its equipment panel on the left.
		int leftWidth = SIDE_WIDTH + (preferLeft ? io.github.sotadevop.sotatweaks.client.enchanting.EquipmentPanel.WIDTH : 0);
		boolean roomLeft = left >= leftWidth + MARGIN;
		boolean right = preferLeft ? !roomLeft && roomRight : roomRight || !roomLeft;
		return right ? imageWidth : -leftWidth;
	}

	/**
	 * Places the backpack slots and the hotbar for the current shape. Called every frame. Menus like
	 * the survival inventory's stay the same while playing, so the hotbar is put back when the
	 * backpack is not below.
	 */
	public static void place(AbstractContainerMenu menu, boolean below, int screenWidth, int left, int imageWidth, boolean preferLeft) {
		Slot first = firstMainSlot(menu);
		if (first == null) {
			return;
		}
		int i = 0;
		for (Slot slot : menu.slots) {
			if (slot instanceof BackpackSlot) {
				int x;
				int y;
				if (below) {
					x = first.x + SLOT * (i % COLUMNS);
					y = first.y + 3 * SLOT + SLOT * (i / COLUMNS);
				} else {
					x = sideLeft(screenWidth, left, imageWidth, preferLeft) + EDGE + 1 + SLOT * (i % ROWS);
					y = EDGE + SIDE_LABEL + 1 + SLOT * (i / ROWS);
				}
				((SlotAccessor) slot).sotatweaks$setX(x);
				((SlotAccessor) slot).sotatweaks$setY(y);
				i++;
			} else if (slot.container instanceof Inventory && slot.getContainerSlot() < HOTBAR && slot.x == first.x + SLOT * slot.getContainerSlot()) {
				((SlotAccessor) slot).sotatweaks$setY(first.y + HOTBAR_GAP + (below ? EXTRA_HEIGHT : 0));
			}
		}
	}

	public static void draw(GuiGraphicsExtractor graphics, Spec spec, AbstractContainerMenu menu, boolean below,
			int screenWidth, int left, int top, int imageWidth, int mouseX, int mouseY, boolean preferLeft) {
		if (below) {
			Slot first = firstMainSlot(menu);
			if (first == null) {
				return;
			}
			int y = top + first.y - 1 + 3 * SLOT;
			blit(graphics, spec, left, y, spec.rowsSrc(), ROWS * SLOT);
			y += ROWS * SLOT;
			blit(graphics, spec, left, y, spec.plainSrc(), PLAIN + SLOT);
			y += PLAIN + SLOT;
			blit(graphics, spec, left, y, spec.bottomSrc(), EDGE);
		} else {
			int x = left + sideLeft(screenWidth, left, imageWidth, preferLeft);
			Skin skin = Skin.get();
			skin.window(graphics, x, top, SIDE_WIDTH, SIDE_HEIGHT);
			graphics.text(Minecraft.getInstance().font, LABEL, x + EDGE + 1, top + EDGE, LABEL_COLOR, false);
			for (int i = 0; i < Backpack.SIZE; i++) {
				skin.slot(graphics, x + EDGE + SLOT * (i % ROWS), top + EDGE + SIDE_LABEL + SLOT * (i / ROWS));
			}
		}
		if (shown()) {
			sortButton(graphics, menu, below, screenWidth, left, top, imageWidth, mouseX, mouseY, preferLeft);
		}
	}

	private static void blit(GuiGraphicsExtractor graphics, Spec spec, int x, int y, int v, int height) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, spec.texture(), x, y, 0, v, WINDOW_WIDTH, height, 256, 256, 0xFFFFFFFF);
	}

	/** With Inventory Profiles Next installed its own sorting covers the backpack, so there is no sort button. */
	private static final boolean IPN = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("inventoryprofilesnext");

	/** Top-left of the sort button on screen, or null (none while IPN is installed). */
	private static int[] sortButtonAt(AbstractContainerMenu menu, boolean below, int screenWidth, int left, int top, int imageWidth,
			boolean preferLeft) {
		if (IPN) {
			return null;
		}
		if (below) {
			Slot first = firstMainSlot(menu);
			int x = preferLeft ? left - MARGIN - BUTTON : left + imageWidth + MARGIN;
			return first == null ? null : new int[] {x, top + first.y - 1 + 3 * SLOT};
		}
		// Above the strip's top right corner: the title row has no room next to "Backpack".
		int x = left + sideLeft(screenWidth, left, imageWidth, preferLeft);
		return new int[] {x + SIDE_WIDTH - BUTTON - 3, top - BUTTON - 1};
	}

	private static void sortButton(GuiGraphicsExtractor graphics, AbstractContainerMenu menu, boolean below, int screenWidth, int left,
			int top, int imageWidth, int mouseX, int mouseY, boolean preferLeft) {
		int[] at = sortButtonAt(menu, below, screenWidth, left, top, imageWidth, preferLeft);
		if (at == null) {
			return;
		}
		boolean hover = mouseX >= at[0] && mouseX < at[0] + BUTTON && mouseY >= at[1] && mouseY < at[1] + BUTTON;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, hover ? BUTTON_HOVER_SPRITE : BUTTON_SPRITE, at[0], at[1], BUTTON, BUTTON);
		// Three bars, longest on top: "sort".
		for (int bar = 0; bar < 3; bar++) {
			int width = 7 - 2 * bar;
			int y = at[1] + 3 + 2 * bar;
			graphics.fill(at[0] + 2, y, at[0] + 2 + width, y + 1, ICON_COLOR);
		}
		if (hover) {
			graphics.setTooltipForNextFrame(Minecraft.getInstance().font, SORT, mouseX, mouseY);
		}
	}

	/** The sort button's top-left on screen in an open screen, or null (for tests). */
	public static int[] sortButtonPosition(AbstractContainerScreen<?> screen) {
		BackpackScreen layout = (BackpackScreen) screen;
		io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor pos =
				(io.github.sotadevop.sotatweaks.client.mixin.equipment.AbstractContainerScreenAccessor) screen;
		return sortButtonAt(screen.getMenu(), layout.sotatweaks$backpackBelow(), screen.width, pos.sotatweaks$leftPos(), pos.sotatweaks$topPos(),
				pos.sotatweaks$imageWidth(), layout.sotatweaks$preferLeft());
	}

	/** Whether a click (screen coordinates) is on the sort button. */
	public static boolean isOverSortButton(AbstractContainerMenu menu, boolean below, int screenWidth, int left, int top, int imageWidth,
			double mouseX, double mouseY, boolean preferLeft) {
		if (!shown()) {
			return false;
		}
		int[] at = sortButtonAt(menu, below, screenWidth, left, top, imageWidth, preferLeft);
		return at != null && mouseX >= at[0] && mouseX < at[0] + BUTTON && mouseY >= at[1] && mouseY < at[1] + BUTTON;
	}

	/**
	 * Creative inventory tab: like the survival inventory, three rows go between the main rows and
	 * the hotbar, the hotbar and the trash slot move down, and the window gets taller (the bottom
	 * tabs follow it, see CreativeModeInventoryScreenMixin). The rows are copied from the tab's own
	 * texture, so they match vanilla or a resource pack. Called every frame on the inventory tab.
	 */
	public static void placeCreative(AbstractContainerMenu menu, Slot destroyItemSlot) {
		boolean shown = shown();
		int i = 0;
		for (Slot slot : menu.slots) {
			if (slot.container instanceof io.github.sotadevop.sotatweaks.backpack.BackpackContainer) {
				((SlotAccessor) slot).sotatweaks$setX(shown ? CREATIVE_X + SLOT * (i % COLUMNS) : -2000);
				((SlotAccessor) slot).sotatweaks$setY(shown ? CREATIVE_ROWS_Y + 3 * SLOT + SLOT * (i / COLUMNS) : -2000);
				i++;
			} else if (slot.container instanceof Inventory
					&& (slot.y == CREATIVE_HOTBAR_Y || slot.y == CREATIVE_HOTBAR_Y + EXTRA_HEIGHT)) {
				// The hotbar, found by its place: in creative the wrapped slots report their menu
				// index (36 to 44) as slot number, not the inventory's 0 to 8.
				((SlotAccessor) slot).sotatweaks$setY(CREATIVE_HOTBAR_Y + (shown ? EXTRA_HEIGHT : 0));
			}
		}
		if (destroyItemSlot != null) {
			((SlotAccessor) destroyItemSlot).sotatweaks$setY(CREATIVE_HOTBAR_Y + (shown ? EXTRA_HEIGHT : 0));
		}
	}

	/** Draws the three extra rows and the moved hotbar part, right after the tab's background. */
	public static void drawCreative(GuiGraphicsExtractor graphics, Identifier texture, int left, int top, int imageWidth, int imageHeight) {
		if (!shown()) {
			return;
		}
		int rowsTop = CREATIVE_ROWS_Y - 1;
		int rowsBottom = rowsTop + 3 * SLOT;
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, top + rowsBottom, 0, rowsTop, imageWidth, EXTRA_HEIGHT, 256, 256,
				0xFFFFFFFF);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, top + rowsBottom + EXTRA_HEIGHT, 0, rowsBottom, imageWidth,
				imageHeight - rowsBottom, 256, 256, 0xFFFFFFFF);
	}

	/** Vanilla's creative inventory tab: main rows start at y 54, the hotbar is at 112, x starts at 9. */
	private static final int CREATIVE_X = 9;
	private static final int CREATIVE_ROWS_Y = 54;
	private static final int CREATIVE_HOTBAR_Y = 112;

	/** Whether a mouse position (relative to the window) is on the side strip. */
	public static boolean isOverSide(int screenWidth, int left, int imageWidth, double x, double y, boolean preferLeft) {
		int sx = sideLeft(screenWidth, left, imageWidth, preferLeft);
		return shown() && x >= sx && x < sx + SIDE_WIDTH && y >= 0 && y < SIDE_HEIGHT;
	}
}
