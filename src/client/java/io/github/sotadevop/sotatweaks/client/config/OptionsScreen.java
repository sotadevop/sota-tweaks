package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Shared layout for one tweak's own settings: title, a gray description line, the widgets the
 * subclass adds in {@link #addOptions}, and Done. Saves when closed.
 */
abstract class OptionsScreen extends Screen {
	protected static final int WIDGET_WIDTH = 200;
	protected static final int WIDGET_HEIGHT = 20;
	protected static final int ROW_HEIGHT = 24;

	private final Screen parent;
	private final Component description;
	private int widgetsTop;

	protected OptionsScreen(Screen parent, String key) {
		super(Component.translatable(key));
		this.parent = parent;
		this.description = Component.translatable(key + ".description");
	}

	@Override
	protected final void init() {
		int x = this.width / 2 - WIDGET_WIDTH / 2;
		this.widgetsTop = this.height / 6 + 16;
		int y = this.addOptions(x, this.widgetsTop);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(x, y + ROW_HEIGHT, WIDGET_WIDTH, WIDGET_HEIGHT)
				.build());
	}

	/** Adds this tweak's widgets starting at y and returns the y below the last one. */
	protected abstract int addOptions(int x, int y);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		graphics.centeredText(this.font, this.description, this.width / 2, this.widgetsTop - 16, 0xFFA0A0A0);
	}

	@Override
	public void onClose() {
		SotaTweaksConfig.save();
		this.minecraft.setScreenAndShow(this.parent);
	}
}
