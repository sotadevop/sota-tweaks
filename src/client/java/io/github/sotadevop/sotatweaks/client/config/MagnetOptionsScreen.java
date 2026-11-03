package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Item Magnet settings: how far it reaches, and whether items you dropped come back. */
public class MagnetOptionsScreen extends OptionsScreen {
	public MagnetOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.magnet");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.Magnet config = SotaTweaksConfig.get().magnet;
		StrengthSlider slider = new StrengthSlider(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, config);
		slider.setTooltip(Tooltip.create(Component.translatable("sotatweaks.magnet.strength.description")));
		this.addRenderableWidget(slider);
		y += ROW_HEIGHT;
		return this.onOff(x, y, "sotatweaks.magnet.own", config.pullOwnDrops, value -> config.pullOwnDrops = value);
	}

	/** Snaps to the strength steps (weak to maximum). */
	private static final class StrengthSlider extends AbstractSliderButton {
		private static final int STEPS = SotaTweaksConfig.Magnet.RANGES.length - 1;
		private final SotaTweaksConfig.Magnet config;

		StrengthSlider(int x, int y, int width, int height, SotaTweaksConfig.Magnet config) {
			super(x, y, width, height, Component.empty(), Math.clamp(config.strength, 0, STEPS) / (double) STEPS);
			this.config = config;
			this.updateMessage();
		}

		private int step() {
			return (int) Math.round(this.value * STEPS);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("sotatweaks.magnet.strength",
					Component.translatable("sotatweaks.magnet.strength." + this.step())));
		}

		@Override
		protected void applyValue() {
			this.config.strength = this.step();
		}
	}
}
