package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** No Durability settings: item wear on/off and the hunger speed slider. */
public class NoDurabilityOptionsScreen extends OptionsScreen {
	/** The slider snaps to steps of this many percent, so values like 37% can't happen by accident. */
	private static final int HUNGER_STEP = 5;

	private int hintY;

	public NoDurabilityOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.nodurability");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.NoDurability config = SotaTweaksConfig.get().noDurability;
		this.addRenderableWidget(CycleButton.booleanBuilder(
						Component.translatable("sotatweaks.nodurability.wear.off"),
						Component.translatable("sotatweaks.nodurability.wear.on"),
						config.noWear)
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable("sotatweaks.nodurability.wear"),
						(button, value) -> config.noWear = value));
		this.addRenderableWidget(new HungerSlider(x, y + ROW_HEIGHT, WIDGET_WIDTH, WIDGET_HEIGHT, config));
		this.hintY = y + 2 * ROW_HEIGHT + 6;
		return y + 3 * ROW_HEIGHT;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, Component.translatable("sotatweaks.nodurability.hunger.hint"),
				this.width / 2, this.hintY, 0xFFA0A0A0);
	}

	/**
	 * Hunger speed from 0% (left, never hungry) to 100% (right, vanilla).
	 * The slider's own value runs from 0.0 to 1.0; the setting is stored as whole percent.
	 */
	private static final class HungerSlider extends AbstractSliderButton {
		private final SotaTweaksConfig.NoDurability config;

		HungerSlider(int x, int y, int width, int height, SotaTweaksConfig.NoDurability config) {
			super(x, y, width, height, Component.empty(), config.hungerPercent / 100.0);
			this.config = config;
			this.updateMessage();
		}

		private int percent() {
			return (int) Math.round(this.value * 100 / HUNGER_STEP) * HUNGER_STEP;
		}

		@Override
		protected void updateMessage() {
			int percent = this.percent();
			Component value = switch (percent) {
				case 0 -> Component.translatable("sotatweaks.nodurability.hunger.none");
				case 100 -> Component.translatable("sotatweaks.nodurability.hunger.vanilla");
				default -> Component.literal(percent + "%");
			};
			this.setMessage(Component.translatable("sotatweaks.nodurability.hunger", value));
		}

		@Override
		protected void applyValue() {
			// Applies at once; written to disk when the screen closes, not on every pixel of a drag.
			this.config.hungerPercent = this.percent();
		}
	}
}
