package io.github.sotadevop.sotatweaks.client.gui;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * A screen with a list of entries that can be shown as rows or as tiles (3 per row), drawn like a
 * game window (see Skin). Used by the Dimension Globe (waypoints) and the Whistle (animals).
 *
 * <p>Each entry has an icon in a slot frame with a colored border, a name in that color and a
 * second line; small buttons (move, favorite, edit, delete) sit at the right of a row, or on a tile
 * while it is hovered. Clicking the entry itself does its main action.
 */
public abstract class TileScreen<T> extends Screen {
	/** A small button of an entry: a symbol, its tooltip and what it does. */
	public record Action(String symbol, Component tooltip, boolean active, Runnable run) {
	}

	private record Hit(Object entry, Action action, int x, int y, int w, int h) {
	}

	protected static final int SLOT = 18;
	private static final int PAD = 7;
	private static final int HEADER = 24;
	private static final int FOOTER = 26;
	private static final int ROW = 24;
	private static final int TILE_H = 46;
	private static final int COLUMNS = 3;
	private static final int GAP = 3;
	private static final int ACTION = 11;
	private static final int LABEL = 0xFF404040;
	private static final int DIM = 0xFF808080;
	private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
	private static final Identifier BUTTON_HOVER = Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");

	protected int left;
	protected int top;
	protected int panelWidth;
	protected int panelHeight;
	private int scroll;
	private String query = "";
	private net.minecraft.client.gui.components.EditBox search;
	private final List<Hit> hits = new ArrayList<>();

	protected TileScreen(Component title) {
		super(title);
	}

	protected abstract List<T> entries();

	/** Where the search looks (all entries, not only the current tab). */
	protected List<T> searchPool() {
		return entries();
	}

	/** Whether an entry matches the search text (lower case). */
	protected boolean matches(T entry, String query) {
		return name(entry).getString().toLowerCase(java.util.Locale.ROOT).contains(query);
	}

	/** Whether a search is active (then manual ordering makes no sense). */
	protected boolean searching() {
		return !this.query.isBlank();
	}

	/** What is listed: the tab's entries, or the search results. */
	protected List<T> shown() {
		if (!searching()) {
			return entries();
		}
		String q = this.query.strip().toLowerCase(java.util.Locale.ROOT);
		return searchPool().stream().filter(entry -> matches(entry, q)).toList();
	}

	/** Width the search field leaves free at the right of the footer (for a button). */
	protected int footerButtonWidth() {
		return 0;
	}

	protected abstract void drawIcon(GuiGraphicsExtractor graphics, T entry, int x, int y, int size);

	protected abstract Component name(T entry);

	protected abstract Component subtitle(T entry);

	/** Border and name color (ARGB). */
	protected abstract int color(T entry);

	/** Greyed out and not clickable (an animal that is resting). */
	protected boolean disabled(T entry) {
		return false;
	}

	protected abstract Component clickHint(T entry);

	protected abstract void open(T entry);

	protected List<Action> actions(T entry) {
		return List.of();
	}

	protected abstract Component emptyText();

	protected abstract boolean grid();

	protected abstract void setGrid(boolean grid);

	/** Extra widgets above the list (tabs) and below it (buttons); y positions of both areas are given. */
	protected void addControls(int headerY, int footerY) {
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(320, this.width - 20);
		this.panelHeight = Math.min(230, this.height - 16);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;
		boolean grid = grid();
		this.addRenderableWidget(Button.builder(Component.literal(grid ? "☰" : "▦"), button -> {
					setGrid(!grid());
					SotaTweaksConfig.save();
					this.rebuildWidgets();
				})
				.bounds(this.left + this.panelWidth - PAD - 20, this.top + 4, 20, 16)
				.tooltip(Tooltip.create(Component.translatable(grid ? "sotatweaks.view.list" : "sotatweaks.view.grid")))
				.build());
		int footerY = this.top + this.panelHeight - FOOTER + 4;
		int buttonRoom = footerButtonWidth() > 0 ? footerButtonWidth() + 4 : 0;
		this.search = new net.minecraft.client.gui.components.EditBox(this.font, this.left + PAD, footerY + 1,
				this.panelWidth - 2 * PAD - buttonRoom, 16, Component.translatable("sotatweaks.search"));
		this.search.setHint(Component.translatable("sotatweaks.search"));
		this.search.setValue(this.query);
		this.search.setResponder(value -> {
			this.query = value;
			this.scroll = 0;
		});
		this.addRenderableWidget(this.search);
		addControls(this.top + 4, footerY);
	}

	private int listX() {
		return this.left + PAD;
	}

	private int listY() {
		return this.top + HEADER;
	}

	private int listW() {
		return this.panelWidth - 2 * PAD;
	}

	private int listH() {
		return this.panelHeight - HEADER - FOOTER;
	}

	private int perPage() {
		return grid() ? (listH() / (TILE_H + GAP)) * COLUMNS : listH() / ROW;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		Skin.get().window(graphics, this.left, this.top, this.panelWidth, this.panelHeight);
		Skin.get().inset(graphics, listX() - 1, listY() - 1, listW() + 2, listH() + 2);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(this.font, this.title, this.left + PAD + 1, this.top + PAD - 1, LABEL, false);
		List<T> entries = shown();
		this.scroll = Math.clamp(this.scroll, 0, Math.max(0, entries.size() - perPage()));
		if (grid()) {
			this.scroll -= this.scroll % COLUMNS;
		}
		this.hits.clear();
		if (entries.isEmpty()) {
			graphics.centeredText(this.font, emptyText(), listX() + listW() / 2, listY() + listH() / 2 - 4, LABEL);
			return;
		}
		Hit hovered = null;
		int end = Math.min(entries.size(), this.scroll + perPage());
		for (int i = this.scroll; i < end; i++) {
			T entry = entries.get(i);
			int n = i - this.scroll;
			Hit hit = grid() ? tile(graphics, entry, n, mouseX, mouseY) : row(graphics, entry, n, mouseX, mouseY);
			if (hit != null) {
				hovered = hit;
			}
		}
		if (entries.size() > perPage()) {
			int track = listH() - 2;
			int bar = Math.max(10, track * perPage() / entries.size());
			int y = listY() + 1 + (track - bar) * this.scroll / Math.max(1, entries.size() - perPage());
			graphics.fill(listX() + listW() - 3, y, listX() + listW() - 1, y + bar, Skin.get().insetLight());
		}
		if (hovered != null) {
			Component tip = hovered.action() != null ? hovered.action().tooltip() : null;
			if (tip == null) {
				@SuppressWarnings("unchecked")
				T entry = (T) hovered.entry();
				tip = disabled(entry) ? subtitle(entry) : clickHint(entry);
			}
			graphics.setTooltipForNextFrame(this.font, tip, mouseX, mouseY);
		}
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** The icon in a slot frame with a colored border (20 x 20), or bigger for tiles. */
	private void frame(GuiGraphicsExtractor graphics, T entry, int x, int y, int size) {
		graphics.fill(x, y, x + size, y + size, disabled(entry) ? DIM : color(entry));
		Skin.get().inset(graphics, x + 1, y + 1, size - 2, size - 2);
		drawIcon(graphics, entry, x + 2, y + 2, size - 4);
	}

	private Hit row(GuiGraphicsExtractor graphics, T entry, int n, int mx, int my) {
		int x = listX() + 2;
		int y = listY() + 2 + n * ROW;
		int w = listW() - 6;
		frame(graphics, entry, x, y, SLOT + 2);
		List<Action> actions = actions(entry);
		int actionsX = x + w - actions.size() * (ACTION + 1);
		Hit result = null;
		for (int a = 0; a < actions.size(); a++) {
			Action action = actions.get(a);
			int ax = actionsX + a * (ACTION + 1);
			int ay = y + (SLOT + 2 - ACTION) / 2;
			if (actionButton(graphics, action, ax, ay, mx, my)) {
				result = new Hit(entry, action, ax, ay, ACTION, ACTION);
			}
			this.hits.add(new Hit(entry, action, ax, ay, ACTION, ACTION));
		}
		int textX = x + SLOT + 6;
		int textW = actionsX - textX - 4;
		int nameColor = disabled(entry) ? DIM : darker(color(entry));
		graphics.text(this.font, clip(name(entry), textW), textX, y + 1, nameColor, false);
		graphics.text(this.font, clip(subtitle(entry), textW), textX, y + 11, disabled(entry) ? DIM : LABEL, false);
		this.hits.add(new Hit(entry, null, x, y, actionsX - x - 2, SLOT + 2));
		if (result == null && inside(mx, my, x, y, actionsX - x - 2, SLOT + 2)) {
			graphics.fill(x - 1, y - 1, x + w + 1, y + SLOT + 3, 0x30FFFFFF);
			result = new Hit(entry, null, x, y, 0, 0);
		}
		return result;
	}

	private Hit tile(GuiGraphicsExtractor graphics, T entry, int n, int mx, int my) {
		int w = (listW() - 6 - (COLUMNS - 1) * GAP) / COLUMNS;
		int x = listX() + 2 + (n % COLUMNS) * (w + GAP);
		int y = listY() + 2 + (n / COLUMNS) * (TILE_H + GAP);
		boolean hover = inside(mx, my, x, y, w, TILE_H);
		if (hover) {
			graphics.fill(x, y, x + w, y + TILE_H, 0x30FFFFFF);
		}
		int size = 30;
		frame(graphics, entry, x + (w - size) / 2, y + 2, size);
		Component name = clip(name(entry), w - 4);
		int nameColor = disabled(entry) ? DIM : darker(color(entry));
		graphics.centeredText(this.font, name, x + w / 2, y + size + 5, nameColor);
		Hit result = hover ? new Hit(entry, null, x, y, 0, 0) : null;
		if (hover) {
			List<Action> actions = actions(entry);
			for (int a = 0; a < actions.size(); a++) {
				Action action = actions.get(a);
				boolean left = a < 2;
				int ax = left ? x + 1 : x + w - (actions.size() - a) * (ACTION + 1);
				int ay = left ? y + 1 + a * (ACTION + 1) : y + 1;
				if (actionButton(graphics, action, ax, ay, mx, my)) {
					result = new Hit(entry, action, ax, ay, ACTION, ACTION);
				}
				this.hits.add(new Hit(entry, action, ax, ay, ACTION, ACTION));
			}
		}
		this.hits.add(new Hit(entry, null, x, y, w, TILE_H));
		return result;
	}

	private boolean actionButton(GuiGraphicsExtractor graphics, Action action, int x, int y, int mx, int my) {
		boolean hover = action.active() && inside(mx, my, x, y, ACTION, ACTION);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, !action.active() ? BUTTON_DISABLED : hover ? BUTTON_HOVER : BUTTON, x, y, ACTION, ACTION);
		graphics.centeredText(this.font, Component.literal(action.symbol()), x + ACTION / 2 + 1, y + 2, action.active() ? 0xFFFFFFFF : 0xFFA0A0A0);
		return inside(mx, my, x, y, ACTION, ACTION);
	}

	/** Darkens bright dye colors a little so names stay readable on the light list. */
	private static int darker(int color) {
		int r = (color >> 16) & 0xFF;
		int g = (color >> 8) & 0xFF;
		int b = color & 0xFF;
		if (r + g + b > 600) {
			return 0xFF404040;
		}
		return 0xFF000000 | (r * 3 / 4) << 16 | (g * 3 / 4) << 8 | b * 3 / 4;
	}

	private Component clip(Component text, int width) {
		String s = text.getString();
		if (this.font.width(s) <= width) {
			return text;
		}
		return Component.literal(this.font.plainSubstrByWidth(s, Math.max(0, width - this.font.width(".."))) + "..")
				.withStyle(text.getStyle());
	}

	@Override
	@SuppressWarnings("unchecked")
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			for (Hit hit : this.hits) {
				if (hit.action() != null && inside((int) event.x(), (int) event.y(), hit.x(), hit.y(), hit.w(), hit.h())) {
					if (hit.action().active()) {
						playClick();
						hit.action().run().run();
					}
					return true;
				}
			}
			for (Hit hit : this.hits) {
				if (hit.action() == null && inside((int) event.x(), (int) event.y(), hit.x(), hit.y(), hit.w(), hit.h())) {
					T entry = (T) hit.entry();
					if (!disabled(entry)) {
						playClick();
						open(entry);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int step = grid() ? COLUMNS : 1;
		this.scroll = Math.max(0, this.scroll - (int) Math.signum(scrollY) * step);
		return true;
	}

	protected void playClick() {
		this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
				net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
