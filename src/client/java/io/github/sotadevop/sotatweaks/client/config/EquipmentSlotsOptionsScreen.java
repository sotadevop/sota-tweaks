package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.EquipmentSlots.Position;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;

/** Equipment Slots settings: each slot on or off, and where the slots sit. */
public class EquipmentSlotsOptionsScreen extends OptionsScreen {
	private int hintY;

	public EquipmentSlotsOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.equipmentslots");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.EquipmentSlots config = SotaTweaksConfig.get().equipmentSlots;
		y = this.toggle(x, y, "headgear", config.headgear, value -> config.headgear = value);
		y = this.toggle(x, y, "elytra", config.elytra, value -> config.elytra = value);
		y = this.toggle(x, y, "totem", config.totem, value -> config.totem = value);
		y = this.toggle(x, y, "light", config.light, value -> config.light = value);
		ElytraHeightSlider elytraHeight = new ElytraHeightSlider(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, config);
		elytraHeight.setTooltip(Tooltip.create(Component.translatable("sotatweaks.equipmentslots.elytraheight.description")));
		this.addRenderableWidget(elytraHeight);
		y += ROW_HEIGHT;
		this.addRenderableWidget(Button.builder(positionLabel(config.position), button -> {
					Position[] all = Position.values();
					config.position = all[(config.position.ordinal() + 1) % all.length];
					button.setMessage(positionLabel(config.position));
				})
				.bounds(x, y, WIDGET_WIDTH, WIDGET_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.equipmentslots.position.hint2")))
				.build());
		// Kept compact so Done still fits on a 240 pixel high screen (GUI scale 2 at 480p).
		this.hintY = y + WIDGET_HEIGHT + 4;
		return y + WIDGET_HEIGHT + 16;
	}

	private int toggle(int x, int y, String slot, boolean value, Consumer<Boolean> set) {
		String key = "sotatweaks.equipmentslots." + slot;
		CycleButton<Boolean> button = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, value)
				.create(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.translatable(key), (b, v) -> set.accept(v));
		button.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
		this.addRenderableWidget(button);
		return y + ROW_HEIGHT;
	}

	private static Component positionLabel(Position position) {
		Component value = Component.translatable("sotatweaks.equipmentslots.position." + position.name().toLowerCase(Locale.ROOT));
		return Component.translatable("sotatweaks.equipmentslots.position", value);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, Component.translatable("sotatweaks.equipmentslots.position.hint"),
				this.width / 2, this.hintY, 0xFFA0A0A0);
	}

	/** Free blocks below you before the elytra opens: Off (vanilla) to 10. */
	private static final class ElytraHeightSlider extends net.minecraft.client.gui.components.AbstractSliderButton {
		private static final int MAX = SotaTweaksConfig.EquipmentSlots.MAX_ELYTRA_MIN_HEIGHT;
		private final SotaTweaksConfig.EquipmentSlots config;

		ElytraHeightSlider(int x, int y, int width, int height, SotaTweaksConfig.EquipmentSlots config) {
			super(x, y, width, height, Component.empty(), config.elytraMinHeight / (double) MAX);
			this.config = config;
			this.updateMessage();
		}

		private int blocks() {
			return (int) Math.round(this.value * MAX);
		}

		@Override
		protected void updateMessage() {
			int blocks = this.blocks();
			this.setMessage(blocks == 0
					? Component.translatable("sotatweaks.equipmentslots.elytraheight.off")
					: Component.translatable("sotatweaks.equipmentslots.elytraheight", blocks));
		}

		@Override
		protected void applyValue() {
			this.config.elytraMinHeight = this.blocks();
		}
	}
}
