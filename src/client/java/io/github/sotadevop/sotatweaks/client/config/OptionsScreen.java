package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Shared layout for one tweak's own settings: title, a gray description line, the widgets the
 * subclass adds in {@link #addOptions}, and Done. Saves when closed.
 */
abstract class OptionsScreen extends Screen {
	protected static final int WIDGET_WIDTH = 200;
	protected static final int WIDGET_HEIGHT = 20;
	protected static final int ROW_HEIGHT = 24;
	private static final int LINE_HEIGHT = 10;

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
		this.widgetsTop = this.height / 6 + 22;
		int y = this.addOptions(x, this.widgetsTop);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(x, y + ROW_HEIGHT, WIDGET_WIDTH, WIDGET_HEIGHT)
				.build());
	}

	/** An on/off option with its explanation as tooltip ("{key}.description"); returns the next row's y. */
	protected int toggle(int x, int y, String key, boolean value, java.util.function.Consumer<Boolean> set) {
		net.minecraft.client.gui.components.CycleButton<Boolean> button = net.minecraft.client.gui.components.CycleButton
				.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, value)
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable(key), (b, v) -> set.accept(v));
		button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(key + ".description")));
		this.addRenderableWidget(button);
		return y + ROW_HEIGHT;
	}

	/** Adds this tweak's widgets starting at y and returns the y below the last one. */
	protected abstract int addOptions(int x, int y);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		// Wrapped, ending just above the widgets, so long descriptions stay readable on small screens.
		List<FormattedCharSequence> lines = this.font.split(this.description, Math.min(this.width - 20, 360));
		int y = this.widgetsTop - 6 - LINE_HEIGHT * lines.size();
		for (FormattedCharSequence line : lines) {
			graphics.centeredText(this.font, line, this.width / 2, y, 0xFFA0A0A0);
			y += LINE_HEIGHT;
		}
	}

	@Override
	public void onClose() {
		SotaTweaksConfig.save();
		this.minecraft.setScreenAndShow(this.parent);
	}
}
