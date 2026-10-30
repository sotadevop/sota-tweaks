package io.github.sotadevop.sotatweaks.client.enchanting;

import io.github.sotadevop.sotatweaks.enchanting.EnchantChoice;
import io.github.sotadevop.sotatweaks.enchanting.EnchantingTable;
import io.github.sotadevop.sotatweaks.client.gui.Skin;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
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
	private static final int EDGE = Skin.WINDOW.padding();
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
	private static final int SCROLLBAR = 3;

	/** Vanilla's label color (packs that recolor labels recolor this too); names in the list use it. */
	private static final int LABEL_COLOR = 0xFF404040;
	/** Vanilla button text: white, gray when disabled; the enchanting table's green for owned levels. */
	private static final int BUTTON_TEXT = 0xFFFFFFFF;
	private static final int BUTTON_TEXT_DISABLED = 0xFFA0A0A0;
	private static final int OWNED_TEXT = 0xFF80FF20;
	/** Vanilla's colors in the offer slots: hovered offer text, the green level number. */
	private static final int PICKED_TEXT = 0xFFFFFF80;
	private static final int OFFER_TEXT = 0xFF685E4A;
	private static final int OFFER_COST = 0xFF80FF20;
	private static final int OFFER_ROW = 19;
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot");
	private static final Identifier SLOT_HOVER_SPRITE = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot_highlighted");
	private static final Identifier SLOT_DISABLED_SPRITE = Identifier.withDefaultNamespace("container/enchanting_table/enchantment_slot_disabled");
	private static final Identifier[] LEVEL_SPRITES = {
			Identifier.withDefaultNamespace("container/enchanting_table/level_1"),
			Identifier.withDefaultNamespace("container/enchanting_table/level_2"),
			Identifier.withDefaultNamespace("container/enchanting_table/level_3")};
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TOOLTIP_DIM = 0xFFA0A0A0;
	private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
	private static final Identifier BUTTON_HOVER = Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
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

	/** The level picked in the list; it shows in the table's first offer slot and is bought by clicking that. */
	private Holder<Enchantment> selected;
	private int selectedLevel;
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
			this.selected = null;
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
		offer(graphics, font, menu, left, top, mouseX, mouseY);
		if (this.pw < 2 * EDGE + 40) {
			return;
		}
		Skin skin = Skin.get();
		skin.window(graphics, this.px, this.py, this.pw, WINDOW_HEIGHT);
		int inner = this.pw - 2 * EDGE;
		Component title = Component.translatable("sotatweaks.enchanting.title");
		Component power = Component.translatable("sotatweaks.enchanting.power", power(menu) + "/" + EnchantChoice.MAX_POWER);
		if (font.width(title) + font.width(power) + 6 <= inner) {
			graphics.text(font, title, this.px + EDGE + 1, this.py + EDGE - 1, LABEL_COLOR, false);
		}
		graphics.text(font, power, this.px + this.pw - EDGE - 1 - font.width(power), this.py + EDGE - 1, LABEL_COLOR, false);

		int ix = insetX();
		int iy = insetY();
		int iw = insetW();
		int ih = insetH();
		skin.inset(graphics, ix, iy, iw, ih);
		this.chips.clear();
		if (this.options.isEmpty()) {
			Component empty = Component.translatable(menu.getSlot(0).getItem().isEmpty() ? "sotatweaks.enchanting.empty" : "sotatweaks.enchanting.none");
			graphics.textWithWordWrap(font, empty, ix + 4, iy + 4, iw - 8, LABEL_COLOR, false);
			return;
		}
		ItemStack stack = menu.getSlot(0).getItem();
		ItemStack lapis = menu.getSlot(1).getItem();
		int rows = Math.min(visibleRows(), this.options.size() - this.scroll);
		int chipsRight = ix + iw - 2 - SCROLLBAR;
		Chip hovered = null;
		Holder<Enchantment> hoveredName = null;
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
			graphics.text(font, name, ix + 3, y + 2, LABEL_COLOR, false);
			if (mouseX >= ix + 1 && mouseX < chipsLeft - 1 && mouseY >= y && mouseY < y + ROW) {
				hoveredName = enchantment;
			}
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
				boolean ok = status == EnchantChoice.Status.OK;
				boolean picked = ok && enchantment.equals(this.selected) && level == this.selectedLevel;
				Identifier sprite = ok ? (hover || picked ? BUTTON_HOVER : BUTTON) : BUTTON_DISABLED;
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, chip.x(), chip.y(), width, CHIP_H);
				Component numeral = numeral(level);
				int textColor = picked ? PICKED_TEXT : ok ? BUTTON_TEXT : status == EnchantChoice.Status.OWNED ? OWNED_TEXT : BUTTON_TEXT_DISABLED;
				graphics.text(font, numeral, chip.x() + (width - font.width(numeral) + 1) / 2, chip.y() + 1, textColor, ok);
			}
		}
		if (this.options.size() > visibleRows()) {
			int trackH = ih - 2;
			int barH = Math.max(8, trackH * visibleRows() / this.options.size());
			int barY = iy + 1 + (trackH - barH) * this.scroll / (this.options.size() - visibleRows());
			graphics.fill(ix + iw - 1 - SCROLLBAR, barY, ix + iw - 1, barY + barH, skin.insetLight());
		}
		if (hovered == null && hoveredName != null) {
			List<Component> lines = new ArrayList<>();
			lines.add(hoveredName.value().description());
			lines.addAll(description(hoveredName));
			graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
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

	/** The selected option and its status now, or null. */
	private EnchantChoice.Option selectedOption() {
		if (this.selected == null) {
			return null;
		}
		for (EnchantChoice.Option option : this.options) {
			if (option.enchantment().equals(this.selected)) {
				return option;
			}
		}
		return null;
	}

	/**
	 * Vanilla's offer area: the picked level shows in the first slot like a vanilla offer (lapis and
	 * levels icon, name, the green level needed), and clicking it enchants. Nothing picked: a hint.
	 */
	private void offer(GuiGraphicsExtractor graphics, Font font, EnchantmentMenu menu, int left, int top, int mouseX, int mouseY) {
		EnchantChoice.Option option = selectedOption();
		ItemStack stack = menu.getSlot(0).getItem();
		EnchantChoice.Status status = option == null ? null
				: EnchantChoice.status(option, this.selectedLevel, stack, menu.getSlot(1).getItem(), player(), power(menu));
		if (status == EnchantChoice.Status.OWNED) {
			this.selected = null;
			option = null;
		}
		int x = left + OFFERS_X;
		if (option == null) {
			int cx = x + OFFERS_W / 2;
			int cy = top + OFFERS_Y + OFFERS_H / 2;
			graphics.centeredText(font, Component.translatable("sotatweaks.enchanting.hint1"), cx, cy - 9, TEXT);
			graphics.centeredText(font, Component.translatable("sotatweaks.enchanting.hint2"), cx, cy + 1, TEXT);
			return;
		}
		int y = top + OFFERS_Y;
		boolean ok = status == EnchantChoice.Status.OK;
		boolean hover = ok && isOverOffer(left, top, mouseX, mouseY);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ok ? (hover ? SLOT_HOVER_SPRITE : SLOT_SPRITE) : SLOT_DISABLED_SPRITE, x, y, OFFERS_W, OFFER_ROW);
		if (ok) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LEVEL_SPRITES[EnchantChoice.lapisCost(this.selectedLevel) - 1], x + 1, y + 1, 16, 16);
		}
		String need = Integer.toString(Math.max(EnchantChoice.requiredLevel(option.enchantment(), this.selectedLevel),
				EnchantChoice.levelCost(stack, this.selectedLevel)));
		int textWidth = 86 - font.width(need);
		String name = Enchantment.getFullname(option.enchantment(), this.selectedLevel).getString();
		if (font.width(name) > textWidth) {
			name = font.plainSubstrByWidth(name, textWidth - font.width("..")) + "..";
		}
		graphics.text(font, name, x + 20, y + 2, hover ? PICKED_TEXT : OFFER_TEXT, false);
		graphics.text(font, need, x + 20 + 86 - font.width(need), y + 9, ok ? OFFER_COST : OFFER_TEXT, true);
		if (hover) {
			Chip chip = new Chip(option, this.selectedLevel, 0, 0, 0);
			List<Component> lines = new ArrayList<>(tooltip(chip, stack, menu.getSlot(1).getItem(), power(menu)));
			lines.add(Component.translatable("sotatweaks.enchanting.confirm").withColor(TOOLTIP_DIM));
			graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}

	private static boolean isOverOffer(int left, int top, double mouseX, double mouseY) {
		return mouseX >= left + OFFERS_X && mouseX < left + OFFERS_X + OFFERS_W && mouseY >= top + OFFERS_Y && mouseY < top + OFFERS_Y + OFFER_ROW;
	}

	/**
	 * What the enchantment does, in gray, wrapped: the text from Enchantment Descriptions if that mod
	 * (or a resource pack) provides one, otherwise the mod's own text for vanilla enchantments.
	 */
	static List<Component> description(Holder<Enchantment> enchantment) {
		var key = enchantment.unwrapKey();
		if (key.isEmpty()) {
			return List.of();
		}
		var id = key.get().identifier();
		String descKey = "enchantment." + id.getNamespace() + "." + id.getPath() + ".desc";
		net.minecraft.locale.Language language = net.minecraft.locale.Language.getInstance();
		if (!language.has(descKey)) {
			descKey = "sotatweaks.enchanting.desc." + id.getPath();
			if (!id.getNamespace().equals("minecraft") || !language.has(descKey)) {
				return List.of();
			}
		}
		List<Component> lines = new ArrayList<>();
		for (var line : Minecraft.getInstance().font.getSplitter().splitLines(Component.translatable(descKey), 170,
				net.minecraft.network.chat.Style.EMPTY)) {
			lines.add(Component.literal(line.getString()).withColor(TOOLTIP_DIM));
		}
		return lines;
	}

	private static String toPlain(net.minecraft.util.FormattedCharSequence line) {
		StringBuilder text = new StringBuilder();
		line.accept((index, style, codePoint) -> {
			text.appendCodePoint(codePoint);
			return true;
		});
		return text.toString();
	}

	private static List<Component> tooltip(Chip chip, ItemStack stack, ItemStack lapis, int power) {
		List<Component> lines = new ArrayList<>();
		Holder<Enchantment> enchantment = chip.option().enchantment();
		lines.add(Enchantment.getFullname(enchantment, chip.level()));
		// What it does: the text of EnchantmentDescriptions (or another mod or pack using its keys),
		// "enchantment.<namespace>.<name>.desc"; nothing when no such text exists.
		enchantment.unwrapKey().ifPresent(key -> {
			String descKey = "enchantment." + key.identifier().getNamespace() + "." + key.identifier().getPath() + ".desc";
			// EnchantmentDescriptions adds its text to every enchantment tooltip by itself.
			if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("enchdesc")
					&& net.minecraft.locale.Language.getInstance().has(descKey)) {
				Minecraft.getInstance().font.split(Component.translatable(descKey).withColor(TOOLTIP_DIM), 180)
						.forEach(line -> lines.add(Component.literal(toPlain(line)).withColor(TOOLTIP_DIM)));
			}
		});
		lines.addAll(description(enchantment));
		EnchantChoice.Status status = EnchantChoice.status(chip.option(), chip.level(), stack, lapis, player(), power);
		if (status != EnchantChoice.Status.OWNED) {
			int levels = EnchantChoice.levelCost(stack, chip.level());
			Component levelText = levels == 1 ? Component.translatable("sotatweaks.enchanting.level")
					: Component.translatable("sotatweaks.enchanting.levels", levels);
			lines.add(Component.translatable("sotatweaks.enchanting.cost", levelText,
					EnchantChoice.lapisCost(chip.level())).withColor(TOOLTIP_DIM));
			lines.add(Component.translatable("sotatweaks.enchanting.needs",
					Math.max(EnchantChoice.requiredLevel(enchantment, chip.level()), EnchantChoice.levelCost(stack, chip.level())))
					.withColor(TOOLTIP_DIM));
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

	/** The level buttons as last drawn. */
	public List<Chip> chips() {
		return List.copyOf(this.chips);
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

	/**
	 * A mouse press, straight from the mouse handler (before other mods or the screen see it, as
	 * some mods swallow left clicks in container screens). A level in the list is picked; a click on
	 * the picked offer buys it. Returns whether the press was used here.
	 */
	public boolean press(EnchantmentMenu menu, int left, int top, double mouseX, double mouseY, int button) {
		Minecraft minecraft = Minecraft.getInstance();
		if (button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || minecraft.gameMode == null || player() == null) {
			return false;
		}
		ItemStack stack = menu.getSlot(0).getItem();
		ItemStack lapis = menu.getSlot(1).getItem();
		Chip chip = chipAt(mouseX, mouseY);
		if (chip != null) {
			if (EnchantChoice.status(chip.option(), chip.level(), stack, lapis, player(), power(menu)) == EnchantChoice.Status.OK) {
				boolean same = chip.option().enchantment().equals(this.selected) && chip.level() == this.selectedLevel;
				this.selected = same ? null : chip.option().enchantment();
				this.selectedLevel = chip.level();
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
			}
			return true;
		}
		EnchantChoice.Option option = selectedOption();
		if (option != null && isOverOffer(left, top, mouseX, mouseY)) {
			if (EnchantChoice.status(option, this.selectedLevel, stack, lapis, player(), power(menu)) == EnchantChoice.Status.OK) {
				int id = EnchantChoice.buttonId(EnchantChoice.registry(player().registryAccess()), option.enchantment(), this.selectedLevel);
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
			}
			return true;
		}
		return isOverPanel(mouseX, mouseY);
	}
}
