package io.github.sotadevop.sotatweaks.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * A small window of slots built from pieces of a container texture, so it matches that window,
 * including with resource packs: the left part of the texture's slot rows (left edge plus slot
 * frames) and its right edge, under a top edge and over the bottom edge.
 *
 * <p>The top-right corner is the texture's top-left corner mirrored, not the texture's own top-right
 * corner: packs often draw something else up there (a crafting panel's corner, for example), which
 * would show as a stray colored tip.
 */
public final class FramedPanel {
	public static final int EDGE = 7;
	public static final int SLOT = 18;
	private static final int WIDTH = 176;
	private static final int RIGHT_EDGE_SRC = WIDTH - EDGE;
	private static final int TEXTURE_GRID = 256;
	private static final int WHITE = 0xFFFFFFFF;

	private FramedPanel() {
	}

	/** Width of a panel with this many slot columns. */
	public static int width(int columns) {
		return EDGE + columns * SLOT + EDGE;
	}

	/** Height of a panel with this many slot rows. */
	public static int height(int rows) {
		return EDGE + rows * SLOT + EDGE;
	}

	/**
	 * Draws a panel; its first slot's item goes at (x + EDGE + 1, y + EDGE + 1).
	 *
	 * @param rowsSrc   texture row where a band of slot rows starts (left edge at x 0)
	 * @param bottomSrc texture row where the window's bottom edge starts
	 */
	public static void draw(GuiGraphicsExtractor graphics, Identifier texture, int rowsSrc, int bottomSrc,
			int x, int y, int columns, int rows) {
		int inner = columns * SLOT;
		topEdge(graphics, texture, x, y, inner);
		for (int r = 0; r < rows; r++) {
			band(graphics, texture, x, y + EDGE + r * SLOT, rowsSrc, SLOT, inner);
		}
		band(graphics, texture, x, y + EDGE + rows * SLOT, bottomSrc, EDGE, inner);
	}

	/** The top edge: the texture's top left part, plus its top-left corner mirrored as the right corner. */
	public static void topEdge(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int inner) {
		blit(graphics, texture, x, y, 0, 0, EDGE + inner, EDGE);
		int right = x + EDGE + inner;
		for (int i = 0; i < EDGE; i++) {
			blit(graphics, texture, right + EDGE - 1 - i, y, i, 0, 1, EDGE);
		}
	}

	/** A band of the texture narrowed to the panel: its left part plus its right edge. */
	public static void band(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int srcY, int height, int inner) {
		blit(graphics, texture, x, y, 0, srcY, EDGE + inner, height);
		blit(graphics, texture, x + EDGE + inner, y, RIGHT_EDGE_SRC, srcY, EDGE, height);
	}

	public static void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int width, int height) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, TEXTURE_GRID, TEXTURE_GRID, WHITE);
	}
}
