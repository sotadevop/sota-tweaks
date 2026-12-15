package io.github.sotadevop.sotatweaks.client.betamenu;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Beta Menu: draws the two backgrounds Beta 1.7.3 used for menus.
 */
public final class BetaBackground {
	/**
	 * The original Beta 1.7.3 dirt. It is Mojang's, so the mod doesn't ship it: a resource pack can
	 * supply it at this path (under the mod's own namespace, so packs that replace Minecraft's dirt
	 * don't affect it). Without one, the pack dirt is drawn.
	 */
	private static final Identifier BETA_DIRT = Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "textures/gui/beta_dirt.png");

	/** The game's dirt block texture, as changed by the active resource packs. */
	private static final Identifier PACK_DIRT = Identifier.withDefaultNamespace("textures/block/dirt.png");

	/** Beta drew one 16 px dirt texture across 32 GUI pixels, so each tile looks twice as big. */
	private static final int TILE_SIZE = 32;

	/** Beta darkened the dirt to a quarter of its brightness (0x40 of 0xFF per channel). */
	private static final int DIRT_TINT = 0xFF404040;

	/** Beta's in-game menu overlay: a dark, see-through gradient over the world, no blur. */
	private static final int INGAME_TOP = 0xC0101010;
	private static final int INGAME_BOTTOM = 0xD0101010;

	private BetaBackground() {
	}

	/** Whether the Beta Menu tweak is switched on; checked on every frame, so toggling applies at once. */
	public static boolean active() {
		return SotaTweaksConfig.get().betaMenu.enabled;
	}

	/**
	 * Tiled, darkened dirt. The texture coordinates come from the screen position, so tiles line up
	 * across separate calls (for example a list area drawn on top of the full background).
	 */
	public static void dirt(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		Identifier texture = SotaTweaksConfig.get().betaMenu.betaDirt && hasBetaDirt() ? BETA_DIRT : PACK_DIRT;
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, x, y, width, height, TILE_SIZE, TILE_SIZE, DIRT_TINT);
	}

	private static boolean hasBetaDirt() {
		return Minecraft.getInstance().getResourceManager().getResource(BETA_DIRT).isPresent();
	}

	/** The see-through gradient used while a world is loaded. */
	public static void inGame(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.fillGradient(x, y, x + width, y + height, INGAME_TOP, INGAME_BOTTOM);
	}
}
