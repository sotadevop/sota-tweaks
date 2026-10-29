package io.github.sotadevop.sotatweaks.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStream;
import java.util.Locale;
import java.util.Optional;

/**
 * How the mod's own GUI parts look: the backpack strip, the equipment slot panel, the enchanting
 * list. They are drawn exactly like the game's windows (same outline, highlight, shadow and rounded
 * corners as vanilla's container textures), in colors read from the inventory texture that is
 * active right now. So without a resource pack they look like Mojang drew them, and a pack that
 * recolors the GUI recolors them too.
 *
 * <p>Supported packs get a tuned layout on top of that. Recolourful Containers (detected by its
 * name or its author tag "Vi_Tul", and only when it really provides the inventory texture) splits
 * the inventory into separate panels; the equipment slots then get a panel in the style of its
 * armor panel, above it. Every other pack uses the vanilla shapes in its own colors.
 */
public final class Skin {
	public static final Identifier INVENTORY_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
	public static final int SLOT = 18;
	private static final int TEXTURE_GRID = 256;
	private static final int WHITE = 0xFFFFFFFF;
	/** A slot frame in the inventory texture: the first slot of the main rows. */
	private static final int SLOT_U = 7;
	private static final int SLOT_V = 83;

	/**
	 * Vanilla's window border, from its container textures: per corner a 4 x 4 pattern, per side 3
	 * pixels. O outline, H highlight, F fill, S shadow, T transparent.
	 */
	public static final Style WINDOW = new Style(
			new String[] {"TTOO", "TOHH", "OHHH", "OHHH"},
			new String[] {"OTTT", "HOTT", "HFOT", "FSSO"},
			new String[] {"OHHF", "TOFS", "TTOS", "TTTO"},
			new String[] {"SSSO", "SSSO", "SSOT", "OOTT"},
			"OHH", "OHH", "SSO", "SSO", 7);

	/** Recolourful Containers' smaller panels (armor, offhand): 1 pixel highlight and shadow. */
	private static final Style RC_PANEL = new Style(
			new String[] {"TTO", "TOH", "OHF"},
			new String[] {"OTT", "HOT", "FSO"},
			new String[] {"OHF", "TOS", "TTO"},
			new String[] {"FSO", "SOT", "OTT"},
			"OH", "OH", "SO", "SO", 4);

	/**
	 * A border style.
	 *
	 * @param padding distance from the panel's edge to the first slot frame
	 */
	public record Style(String[] topLeft, String[] topRight, String[] bottomLeft, String[] bottomRight,
			String top, String left, String right, String bottom, int padding) {
		int corner() {
			return this.topLeft.length;
		}
	}

	/** Colors for O, H, F, S. */
	private record Colors(int outline, int highlight, int fill, int shadow) {
	}

	private static String checkedPacks;
	/** A sunken box like a slot frame: dark top and left, light bottom and right. */
	private record Sunken(int dark, int inner, int light) {
	}

	private static Skin current = new Skin(false, new Colors(0xFF000000, 0xFFFFFFFF, 0xFFC6C6C6, 0xFF555555),
			new Colors(0xFF000000, 0xFFFFFFFF, 0xFFC6C6C6, 0xFF555555), new Sunken(0xFF373737, 0xFF8B8B8B, 0xFFFFFFFF));

	private final boolean recolourful;
	private final Colors window;
	private final Colors panel;
	private final Sunken sunken;

	private Skin(boolean recolourful, Colors window, Colors panel, Sunken sunken) {
		this.recolourful = recolourful;
		this.window = window;
		this.panel = panel;
		this.sunken = sunken;
	}

	/** The skin for the active resource packs (worked out again when they change). */
	public static Skin get() {
		Minecraft minecraft = Minecraft.getInstance();
		String packs = String.join(",", minecraft.getResourcePackRepository().getSelectedIds());
		if (!packs.equals(checkedPacks)) {
			checkedPacks = packs;
			current = load(minecraft);
		}
		return current;
	}

	/** Whether Recolourful Containers provides the inventory texture. */
	public boolean recolourful() {
		return this.recolourful;
	}

	/** The style of a small panel next to the inventory (the equipment slots). */
	public Style panelStyle() {
		return this.recolourful ? RC_PANEL : WINDOW;
	}

	private static Skin load(Minecraft minecraft) {
		Optional<Resource> resource = minecraft.getResourceManager().getResource(INVENTORY_TEXTURE);
		if (resource.isEmpty()) {
			return current;
		}
		boolean recolourful = isRecolourful(minecraft, resource.get().sourcePackId());
		try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
			int scale = Math.max(1, image.getWidth() / TEXTURE_GRID);
			// Clean spots of the main window's left and right side, in vanilla and in packs.
			Colors window = new Colors(argb(image, scale, 0, 120), argb(image, scale, 1, 120), argb(image, scale, 4, 120),
					argb(image, scale, 174, 120));
			Colors panel = recolourful
					? new Colors(argb(image, scale, 3, 40), argb(image, scale, 4, 40), argb(image, scale, 5, 40), argb(image, scale, 27, 40))
					: window;
			Sunken sunken = new Sunken(argb(image, scale, SLOT_U, SLOT_V + 1), argb(image, scale, SLOT_U + 1, SLOT_V + 1),
					argb(image, scale, SLOT_U + SLOT - 1, SLOT_V + 1));
			return new Skin(recolourful, window, panel, sunken);
		} catch (Exception e) {
			SotaTweaks.LOGGER.warn("Could not read {}, using vanilla colors for panels", INVENTORY_TEXTURE, e);
			return current;
		}
	}

	private static boolean isRecolourful(Minecraft minecraft, String sourcePackId) {
		for (Pack pack : minecraft.getResourcePackRepository().getSelectedPacks()) {
			if (!pack.getId().equals(sourcePackId)) {
				continue;
			}
			String title = pack.getTitle().getString().toLowerCase(Locale.ROOT);
			String description = pack.getDescription().getString();
			return title.contains("recolourful") || description.contains("Vi_Tul");
		}
		return false;
	}

	/** A pixel as ARGB, fully opaque. */
	private static int argb(NativeImage image, int scale, int x, int y) {
		return image.getPixel(x * scale, y * scale) | 0xFF000000;
	}

	/** A window-style panel (like a container window). */
	public void window(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		draw(graphics, WINDOW, this.window, x, y, width, height);
	}

	/** A small panel next to the inventory, in the skin's panel style. */
	public void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		draw(graphics, panelStyle(), this.panel, x, y, width, height);
	}

	/** A sunken box in the style of a slot frame, for lists. */
	public void inset(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		Sunken c = this.sunken;
		graphics.fill(x, y, x + width, y + height, c.inner());
		graphics.fill(x, y, x + width - 1, y + 1, c.dark());
		graphics.fill(x, y, x + 1, y + height - 1, c.dark());
		graphics.fill(x + 1, y + height - 1, x + width, y + height, c.light());
		graphics.fill(x + width - 1, y + 1, x + width, y + height, c.light());
	}

	/** The light color of slot frames (for small marks drawn on an inset, like a scroll bar). */
	public int insetLight() {
		return this.sunken.light();
	}

	/** A slot frame (18 x 18, the item goes 1 pixel inside), copied from the inventory texture. */
	public void slot(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_TEXTURE, x, y, SLOT_U, SLOT_V, SLOT, SLOT, TEXTURE_GRID, TEXTURE_GRID, WHITE);
	}

	private static void draw(GuiGraphicsExtractor graphics, Style style, Colors colors, int x, int y, int width, int height) {
		int c = style.corner();
		int top = style.top().length();
		int left = style.left().length();
		int right = style.right().length();
		int bottom = style.bottom().length();
		graphics.fill(x + left, y + top, x + width - right, y + height - bottom, colors.fill());
		for (int i = 0; i < top; i++) {
			graphics.fill(x + c, y + i, x + width - c, y + i + 1, color(style.top().charAt(i), colors));
		}
		for (int i = 0; i < bottom; i++) {
			int row = y + height - bottom + i;
			graphics.fill(x + c, row, x + width - c, row + 1, color(style.bottom().charAt(i), colors));
		}
		for (int i = 0; i < left; i++) {
			graphics.fill(x + i, y + c, x + i + 1, y + height - c, color(style.left().charAt(i), colors));
		}
		for (int i = 0; i < right; i++) {
			int column = x + width - right + i;
			graphics.fill(column, y + c, column + 1, y + height - c, color(style.right().charAt(i), colors));
		}
		corner(graphics, style.topLeft(), colors, x, y);
		corner(graphics, style.topRight(), colors, x + width - c, y);
		corner(graphics, style.bottomLeft(), colors, x, y + height - c);
		corner(graphics, style.bottomRight(), colors, x + width - c, y + height - c);
	}

	private static void corner(GuiGraphicsExtractor graphics, String[] pattern, Colors colors, int x, int y) {
		for (int row = 0; row < pattern.length; row++) {
			for (int column = 0; column < pattern[row].length(); column++) {
				char code = pattern[row].charAt(column);
				if (code != 'T') {
					graphics.fill(x + column, y + row, x + column + 1, y + row + 1, color(code, colors));
				}
			}
		}
	}

	private static int color(char code, Colors colors) {
		return switch (code) {
			case 'O' -> colors.outline();
			case 'H' -> colors.highlight();
			case 'S' -> colors.shadow();
			default -> colors.fill();
		};
	}
}
