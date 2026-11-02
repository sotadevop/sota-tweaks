package io.github.sotadevop.sotatweaks.client.shulker;

import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.shulker.ShulkerBoxes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

/**
 * A filled shulker box's tooltip: its 27 slots as 3 rows of 9, the same slot frames as the
 * inventory (so resource packs recolor them too), with item counts. A thin bar in the box's color
 * sits under the grid.
 */
public final class ShulkerPreviewTooltip implements ClientTooltipComponent {
	private static final int COLUMNS = 9;
	private static final int ROWS = ShulkerBoxes.SIZE / COLUMNS;
	private static final int BAR = 2;
	private static final int GAP = 2;

	private final ShulkerBoxes.Preview preview;

	ShulkerPreviewTooltip(ShulkerBoxes.Preview preview) {
		this.preview = preview;
	}

	@Override
	public int getWidth(Font font) {
		return COLUMNS * Skin.SLOT;
	}

	@Override
	public int getHeight(Font font) {
		return ROWS * Skin.SLOT + (this.preview.color() != null ? GAP + BAR : 0) + GAP;
	}

	@Override
	public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
		Skin skin = Skin.get();
		for (int i = 0; i < ShulkerBoxes.SIZE; i++) {
			int slotX = x + (i % COLUMNS) * Skin.SLOT;
			int slotY = y + (i / COLUMNS) * Skin.SLOT;
			skin.slot(graphics, slotX, slotY);
			ItemStack stack = this.preview.items().get(i);
			if (!stack.isEmpty()) {
				graphics.item(stack, slotX + 1, slotY + 1);
				graphics.itemDecorations(font, stack, slotX + 1, slotY + 1);
			}
		}
		if (this.preview.color() != null) {
			int barY = y + ROWS * Skin.SLOT + GAP;
			graphics.fill(x, barY, x + COLUMNS * Skin.SLOT, barY + BAR, 0xFF000000 | this.preview.color().getTextureDiffuseColor());
		}
	}
}
