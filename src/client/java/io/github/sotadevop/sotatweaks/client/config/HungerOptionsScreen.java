package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Hunger settings: the hunger speed slider. */
public class HungerOptionsScreen extends OptionsScreen {
	/** The slider snaps to steps of this many percent, so values like 37% can't happen by accident. */
	private static final int STEP = 5;

	private int hintY;

	public HungerOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.hunger");
	}

	@Override
	protected int addOptions(int x, int y) {
		this.addRenderableWidget(new HungerSlider(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, SotaTweaksConfig.get().hunger));
		this.hintY = y + ROW_HEIGHT + 6;
		return y + 2 * ROW_HEIGHT;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, Component.translatable("sotatweaks.hunger.hint"), this.width / 2, this.hintY, 0xFFA0A0A0);
	}

	/**
	 * Hunger speed from 0% (left, never hungry) to 100% (right, vanilla).
	 * The slider's own value runs from 0.0 to 1.0; the setting is stored as whole percent.
	 */
	private static final class HungerSlider extends AbstractSliderButton {
		private final SotaTweaksConfig.Hunger config;

		HungerSlider(int x, int y, int width, int height, SotaTweaksConfig.Hunger config) {
			super(x, y, width, height, Component.empty(), config.percent / 100.0);
			this.config = config;
			this.updateMessage();
		}

		private int percent() {
			return (int) Math.round(this.value * 100 / STEP) * STEP;
		}

		@Override
		protected void updateMessage() {
			int percent = this.percent();
			Component value = switch (percent) {
				case 0 -> Component.translatable("sotatweaks.hunger.none");
				case 100 -> Component.translatable("sotatweaks.hunger.vanilla");
				default -> Component.literal(percent + "%");
			};
			this.setMessage(Component.translatable("sotatweaks.hunger.slider", value));
		}

		@Override
		protected void applyValue() {
			// Applies at once; written to disk when the screen closes, not on every pixel of a drag.
			this.config.percent = this.percent();
		}
	}
}
