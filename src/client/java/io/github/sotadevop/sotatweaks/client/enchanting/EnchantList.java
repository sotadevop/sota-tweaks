package io.github.sotadevop.sotatweaks.client.enchanting;

import io.github.sotadevop.sotatweaks.enchanting.EnchantChoice;
import io.github.sotadevop.sotatweaks.enchanting.EnchantingTable;
import io.github.sotadevop.sotatweaks.client.gui.FramedPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.List;

/**
 * The list of enchantments next to the enchanting table: one row per enchantment that fits the
 * item, with a button per level. Green: can be bought now; gray: not yet (hover for why);
 * purple: already on the item. Clicking a green level sends the choice to the server, which checks
 * it again (EnchantChoice) before enchanting.
 *
 * <p>The panel is attached to the window's side, built from the inventory texture like the
 * backpack strip; the list itself sits on a dark inset so its text is readable with any pack.
 */
public final class EnchantList {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
	private static final int PLAIN_SRC = 137;
	private static final int PLAIN = 4;
	private static final int BOTTOM_SRC = 159;
	private static final int EDGE = FramedPanel.EDGE;
	private static final int WINDOW_WIDTH = 176;
	private static final int WINDOW_HEIGHT = 166;
	private static final int MAX_WIDTH = 150;
	private static final int MIN_WIDTH = 110;
	private static final int MARGIN = 2;
	private static final int HEADER = 11;
	private static final int ROW = 12;
	/** A level button is its numeral plus this much padding; at least CHIP_MIN wide. */
	private static final int CHIP_PAD = 4;
	private static final int CHIP_MIN = 9;
	private static final int CHIP_H = 10;
	private static final int CHIP_GAP = 1;
	private static final int SCROLLBAR = 4;

	private static final int LABEL_COLOR = 0xFF404040;
	private static final int INSET = 0xE0101010;
	private static final int INSET_BORDER = 0xFF000000;
	private static final int TEXT = 0xFFE0E0E0;
	private static final int TEXT_DIM = 0xFF808080;
	private static final int CHIP_OK = 0xFF2F6B2A;
	private static final int CHIP_OK_HOVER = 0xFF46A03E;
	private static final int CHIP_OWNED = 0xFF5B3F8C;
	private static final int CHIP_NO = 0xFF3A3A3A;
	private static final int CHIP_NO_HOVER = 0xFF505050;
	private static final int CHIP_BORDER = 0xFF000000;
	/** Vanilla's offer area in the table window, where the hint goes instead of the random offers. */
	private static final int OFFERS_X = 60;
	private static final int OFFERS_Y = 14;
	private static final int OFFERS_W = 108;
	private static final int OFFERS_H = 57;

	/** A level button on screen. */
	public record Chip(EnchantChoice.Option option, int level, int x, int y, int width) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + width && my >= y && my < y + CHIP_H;
		}
	}

	private int scroll;
	private ItemStack shownFor = ItemStack.EMPTY;
	private List<EnchantChoice.Option> options = List.of();
	private final List<Chip> chips = new ArrayList<>();
	private int px;
	private int py;
	private int pw;

	private static Player player() {
		return Minecraft.getInstance().player;
	}

	private static int power(EnchantmentMenu menu) {
		return ((EnchantingTable) menu).sotatweaks$power();
	}

	/** Works out the panel's place and the rows for the item now in the table. */
	private void update(EnchantmentMenu menu, int screenWidth, int left, int top) {
		int right = screenWidth - (left + WINDOW_WIDTH) - MARGIN;
		int leftRoom = left - MARGIN;
		if (right >= MIN_WIDTH || right >= leftRoom) {
			this.pw = Math.min(MAX_WIDTH, right);
			this.px = left + WINDOW_WIDTH;
		} else {
			this.pw = Math.min(MAX_WIDTH, leftRoom);
			this.px = left - this.pw;
		}
		this.py = top;
		ItemStack stack = menu.getSlot(0).getItem();
		if (!ItemStack.isSameItemSameComponents(stack, this.shownFor)) {
			if (!ItemStack.isSameItem(stack, this.shownFor)) {
				this.scroll = 0;
			}
			this.shownFor = stack.copy();
			this.options = player() == null ? List.of() : EnchantChoice.options(stack, player().registryAccess());
		}
		this.scroll = Math.clamp(this.scroll, 0, Math.max(0, this.options.size() - visibleRows()));
	}

	private int insetX() {
		return this.px + EDGE;
	}

	private int insetY() {
		return this.py + EDGE + HEADER;
	}

	private int insetW() {
		return this.pw - 2 * EDGE;
	}

	private int insetH() {
		return WINDOW_HEIGHT - 2 * EDGE - HEADER;
	}

	private int visibleRows() {
		return (insetH() - 2) / ROW;
	}

	public void draw(GuiGraphicsExtractor graphics, EnchantmentMenu menu, int screenWidth, int left, int top, int mouseX, int mouseY) {
		update(menu, screenWidth, left, top);
		Font font = Minecraft.getInstance().font;
		hint(graphics, font, left, top);
		if (this.pw < 2 * EDGE + 40) {
			return;
		}
		int inner = this.pw - 2 * EDGE;
		FramedPanel.topEdge(graphics, TEXTURE, this.px, this.py, inner);
		for (int y = EDGE; y < WINDOW_HEIGHT - EDGE; y += PLAIN) {
			FramedPanel.band(graphics, TEXTURE, this.px, this.py + y, PLAIN_SRC, Math.min(PLAIN, WINDOW_HEIGHT - EDGE - y), inner);
		}
		FramedPanel.band(graphics, TEXTURE, this.px, this.py + WINDOW_HEIGHT - EDGE, BOTTOM_SRC, EDGE, inner);

		graphics.text(font, Component.translatable("sotatweaks.enchanting.title"), this.px + EDGE + 1, this.py + EDGE, LABEL_COLOR, false);
		Component power = Component.translatable("sotatweaks.enchanting.power", power(menu) + "/" + EnchantChoice.MAX_POWER);
		graphics.text(font, power, this.px + this.pw - EDGE - 1 - font.width(power), this.py + EDGE, LABEL_COLOR, false);

		int ix = insetX();
		int iy = insetY();
		int iw = insetW();
		int ih = insetH();
		graphics.fill(ix, iy, ix + iw, iy + ih, INSET);
		graphics.outline(ix, iy, iw, ih, INSET_BORDER);
		this.chips.clear();
		if (this.options.isEmpty()) {
			Component empty = Component.translatable(menu.getSlot(0).getItem().isEmpty() ? "sotatweaks.enchanting.empty" : "sotatweaks.enchanting.none");
			graphics.textWithWordWrap(font, empty, ix + 4, iy + 4, iw - 8, TEXT_DIM, false);
			return;
		}
		ItemStack stack = menu.getSlot(0).getItem();
		ItemStack lapis = menu.getSlot(1).getItem();
		int rows = Math.min(visibleRows(), this.options.size() - this.scroll);
		int chipsRight = ix + iw - 2 - SCROLLBAR;
		Chip hovered = null;
		for (int r = 0; r < rows; r++) {
			EnchantChoice.Option option = this.options.get(this.scroll + r);
			Holder<Enchantment> enchantment = option.enchantment();
			int y = iy + 1 + r * ROW;
			int max = enchantment.value().getMaxLevel();
			int chipsLeft = chipsRight + CHIP_GAP;
			for (int level = 1; level <= max; level++) {
				chipsLeft -= chipWidth(font, level) + CHIP_GAP;
			}
			String name = enchantment.value().description().getString();
			int nameRoom = chipsLeft - (ix + 3) - 2;
			if (font.width(name) > nameRoom) {
				name = font.plainSubstrByWidth(name, nameRoom - font.width("..")) + "..";
			}
			graphics.text(font, name, ix + 3, y + 2, option.compatible() ? TEXT : TEXT_DIM, false);
			int chipX = chipsLeft;
			for (int level = 1; level <= max; level++) {
				int width = chipWidth(font, level);
				Chip chip = new Chip(option, level, chipX, y + 1, width);
				chipX += width + CHIP_GAP;
				this.chips.add(chip);
				boolean hover = chip.contains(mouseX, mouseY);
				if (hover) {
					hovered = chip;
				}
				EnchantChoice.Status status = EnchantChoice.status(option, level, stack, lapis, player(), power(menu));
				int color = switch (status) {
					case OK -> hover ? CHIP_OK_HOVER : CHIP_OK;
					case OWNED -> CHIP_OWNED;
					default -> hover ? CHIP_NO_HOVER : CHIP_NO;
				};
				graphics.fill(chip.x(), chip.y(), chip.x() + width, chip.y() + CHIP_H, color);
				graphics.outline(chip.x(), chip.y(), width, CHIP_H, CHIP_BORDER);
				Component numeral = numeral(level);
				int textColor = status == EnchantChoice.Status.OK || status == EnchantChoice.Status.OWNED ? TEXT : TEXT_DIM;
				graphics.text(font, numeral, chip.x() + (width - font.width(numeral) + 1) / 2, chip.y() + 1, textColor, false);
			}
		}
		if (this.options.size() > visibleRows()) {
			int trackH = ih - 2;
			int barH = Math.max(8, trackH * visibleRows() / this.options.size());
			int barY = iy + 1 + (trackH - barH) * this.scroll / (this.options.size() - visibleRows());
			graphics.fill(ix + iw - 1 - SCROLLBAR + 1, barY, ix + iw - 2, barY + barH, TEXT_DIM);
		}
		if (hovered != null) {
			graphics.setComponentTooltipForNextFrame(font, tooltip(hovered, stack, lapis, power(menu)), mouseX, mouseY);
		}
	}

	private static Component numeral(int level) {
		return Component.translatable("enchantment.level." + level);
	}

	private static int chipWidth(Font font, int level) {
		return Math.max(CHIP_MIN, font.width(numeral(level)) + CHIP_PAD);
	}

	/** The text in vanilla's offer area: where to choose instead. */
	private static void hint(GuiGraphicsExtractor graphics, Font font, int left, int top) {
		int cx = left + OFFERS_X + OFFERS_W / 2;
		int cy = top + OFFERS_Y + OFFERS_H / 2;
		graphics.centeredText(font, Component.translatable("sotatweaks.enchanting.hint1"), cx, cy - 9, TEXT);
		graphics.centeredText(font, Component.translatable("sotatweaks.enchanting.hint2"), cx, cy + 1, TEXT);
	}

	private static List<Component> tooltip(Chip chip, ItemStack stack, ItemStack lapis, int power) {
		List<Component> lines = new ArrayList<>();
		Holder<Enchantment> enchantment = chip.option().enchantment();
		lines.add(Enchantment.getFullname(enchantment, chip.level()));
		EnchantChoice.Status status = EnchantChoice.status(chip.option(), chip.level(), stack, lapis, player(), power);
		if (status != EnchantChoice.Status.OWNED) {
			lines.add(Component.translatable("sotatweaks.enchanting.cost", EnchantChoice.levelCost(stack, chip.level()),
					EnchantChoice.lapisCost(chip.level())).withColor(TEXT_DIM));
			lines.add(Component.translatable("sotatweaks.enchanting.needs",
					Math.max(EnchantChoice.requiredLevel(enchantment, chip.level()), EnchantChoice.levelCost(stack, chip.level())))
					.withColor(TEXT_DIM));
		}
		String reason = switch (status) {
			case OK -> null;
			case OWNED -> "owned";
			case SHELVES -> "shelves";
			case INCOMPATIBLE -> "incompatible";
			case LEVELS -> "levels";
			case LAPIS -> "lapis";
		};
		if (reason != null) {
			lines.add(Component.translatable("sotatweaks.enchanting.status." + reason, power).withColor(0xFFFF5555));
		}
		return lines;
	}

	/** The level button under the mouse (as last drawn), or null. */
	public Chip chipAt(double mouseX, double mouseY) {
		for (Chip chip : this.chips) {
			if (chip.contains(mouseX, mouseY)) {
				return chip;
			}
		}
		return null;
	}

	public boolean isOverPanel(double mouseX, double mouseY) {
		return this.pw > 0 && mouseX >= this.px && mouseX < this.px + this.pw && mouseY >= this.py && mouseY < this.py + WINDOW_HEIGHT;
	}

	public boolean scroll(double mouseX, double mouseY, double amount) {
		if (!isOverPanel(mouseX, mouseY) || this.options.size() <= visibleRows()) {
			return false;
		}
		this.scroll = Math.clamp(this.scroll - (int) Math.signum(amount), 0, this.options.size() - visibleRows());
		return true;
	}

	/** Sends a click on a level to the server, if it can be bought now. */
	public boolean click(EnchantmentMenu menu, double mouseX, double mouseY) {
		Chip chip = chipAt(mouseX, mouseY);
		Minecraft minecraft = Minecraft.getInstance();
		if (chip == null || minecraft.gameMode == null || player() == null) {
			return false;
		}
		ItemStack stack = menu.getSlot(0).getItem();
		if (EnchantChoice.status(chip.option(), chip.level(), stack, menu.getSlot(1).getItem(), player(), power(menu))
				== EnchantChoice.Status.OK) {
			int id = EnchantChoice.buttonId(EnchantChoice.registry(player().registryAccess()), chip.option().enchantment(), chip.level());
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
		}
		return true;
	}
}
