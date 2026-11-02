package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Auto-Replant settings: how long a sapling lies on the ground before it plants itself. */
public class ReplantOptionsScreen extends OptionsScreen {
	public ReplantOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.replant");
	}

	@Override
	protected int addOptions(int x, int y) {
		DelaySlider slider = new DelaySlider(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, SotaTweaksConfig.get().replant);
		slider.setTooltip(Tooltip.create(Component.translatable("sotatweaks.replant.delay.description")));
		this.addRenderableWidget(slider);
		return y + ROW_HEIGHT;
	}

	/** 1 (left) to 60 seconds (right); the slider's own value runs from 0.0 to 1.0. */
	private static final class DelaySlider extends AbstractSliderButton {
		private static final int MIN = 1;
		private static final int MAX = SotaTweaksConfig.Replant.MAX_DELAY_SECONDS;
		private final SotaTweaksConfig.Replant config;

		DelaySlider(int x, int y, int width, int height, SotaTweaksConfig.Replant config) {
			super(x, y, width, height, Component.empty(), (config.delayTicks() / 20 - MIN) / (double) (MAX - MIN));
			this.config = config;
			this.updateMessage();
		}

		private int seconds() {
			return MIN + (int) Math.round(this.value * (MAX - MIN));
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("sotatweaks.replant.delay", this.seconds()));
		}

		@Override
		protected void applyValue() {
			this.config.delay = this.seconds();
		}
	}
}
