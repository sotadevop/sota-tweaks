package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.ElytraSlot.Position;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Elytra Slot settings: where the slot sits in the survival inventory. */
public class ElytraSlotOptionsScreen extends OptionsScreen {
	private int hintY;

	public ElytraSlotOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.elytraslot");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.ElytraSlot config = SotaTweaksConfig.get().elytraSlot;
		this.addRenderableWidget(Button.builder(label(config.position), button -> {
					Position[] all = Position.values();
					config.position = all[(config.position.ordinal() + 1) % all.length];
					button.setMessage(label(config.position));
				})
				.bounds(x, y, WIDGET_WIDTH, WIDGET_HEIGHT)
				.build());
		this.hintY = y + ROW_HEIGHT + 6;
		return y + 2 * ROW_HEIGHT;
	}

	private static Component label(Position position) {
		Component value = Component.translatable("sotatweaks.elytraslot.position." + position.name().toLowerCase(Locale.ROOT));
		return Component.translatable("sotatweaks.elytraslot.position", value);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, Component.translatable("sotatweaks.elytraslot.position.hint"),
				this.width / 2, this.hintY, 0xFFA0A0A0);
	}
}
