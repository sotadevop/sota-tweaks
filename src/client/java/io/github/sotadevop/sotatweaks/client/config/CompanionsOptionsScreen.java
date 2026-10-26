package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.companions.Companions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Companions settings: how long until a knocked-out companion comes back. */
public class CompanionsOptionsScreen extends OptionsScreen {
	/** The slider snaps to half minutes. */
	private static final int STEP_SECONDS = 30;

	private int hintY;

	public CompanionsOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.companions");
	}

	@Override
	protected int addOptions(int x, int y) {
		this.addRenderableWidget(new DelaySlider(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, SotaTweaksConfig.get().companions));
		this.hintY = y + ROW_HEIGHT + 6;
		return y + 2 * ROW_HEIGHT;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, Component.translatable("sotatweaks.companions.hint"), this.width / 2, this.hintY, 0xFFA0A0A0);
	}

	/** 0 (left) to 30 minutes (right); the slider's own value runs from 0.0 to 1.0. */
	private static final class DelaySlider extends AbstractSliderButton {
		private static final int MAX = SotaTweaksConfig.Companions.MAX_DELAY_SECONDS;
		private final SotaTweaksConfig.Companions config;

		DelaySlider(int x, int y, int width, int height, SotaTweaksConfig.Companions config) {
			super(x, y, width, height, Component.empty(), config.delaySeconds() / (double) MAX);
			this.config = config;
			this.updateMessage();
		}

		private int seconds() {
			return (int) Math.round(this.value * MAX / STEP_SECONDS) * STEP_SECONDS;
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("sotatweaks.companions.slider", Companions.formatDelay(this.seconds())));
		}

		@Override
		protected void applyValue() {
			this.config.delay = this.seconds();
		}
	}
}
