package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Main settings screen, opened from Mod Menu's "Configure" button: one row per tweak with an on/off
 * switch, plus an "Options..." button for the tweaks that have more settings. Hovering a switch shows
 * what the tweak does. Every change is saved at once and applies immediately.
 */
public class SotaTweaksScreen extends Screen {
	private static final int TOGGLE_WIDTH = 200;
	private static final int OPTIONS_WIDTH = 100;
	private static final int GAP = 8;
	private static final int ROW_HEIGHT = 24;
	private static final int BUTTON_HEIGHT = 20;

	private final Screen parent;
	private int rowsBottom;

	public SotaTweaksScreen(Screen parent) {
		super(Component.translatable("sotatweaks.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		SotaTweaksConfig config = SotaTweaksConfig.get();
		int left = this.width / 2 - (TOGGLE_WIDTH + GAP + OPTIONS_WIDTH) / 2;
		int y = this.height / 6 - 8;

		y = row(left, y, "sotatweaks.betamenu", () -> config.betaMenu.enabled, v -> config.betaMenu.enabled = v,
				BetaMenuOptionsScreen::new);
		y = row(left, y, "sotatweaks.nodurability", () -> config.noDurability.enabled, v -> config.noDurability.enabled = v, null);
		y = row(left, y, "sotatweaks.hunger", () -> config.hunger.enabled, v -> config.hunger.enabled = v,
				HungerOptionsScreen::new);
		y = row(left, y, "sotatweaks.equipmentslots", () -> config.equipmentSlots.enabled, v -> config.equipmentSlots.enabled = v,
				EquipmentSlotsOptionsScreen::new);
		y = row(left, y, "sotatweaks.magicmirror", () -> config.magicMirror.enabled, v -> config.magicMirror.enabled = v, null);
		y = row(left, y, "sotatweaks.keepinventory", () -> config.keepInventory.enabled, v -> config.keepInventory.enabled = v, null);
		this.rowsBottom = y;

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(this.width / 2 - 100, y + ROW_HEIGHT, 200, BUTTON_HEIGHT)
				.build());
	}

	/**
	 * Adds one tweak's row and returns the y of the next row.
	 *
	 * @param key           translation key of the tweak; "{key}.description" is used as the tooltip
	 * @param optionsScreen opens the tweak's own settings, or null if it has none
	 */
	private int row(int x, int y, String key, Supplier<Boolean> enabled, Consumer<Boolean> setEnabled,
			Function<Screen, Screen> optionsScreen) {
		Button options = null;
		if (optionsScreen != null) {
			options = Button.builder(Component.translatable("sotatweaks.settings.options"),
							button -> this.minecraft.setScreenAndShow(optionsScreen.apply(this)))
					.bounds(x + TOGGLE_WIDTH + GAP, y, OPTIONS_WIDTH, BUTTON_HEIGHT)
					.build();
			options.active = enabled.get();
		}
		Button optionsButton = options;

		CycleButton<Boolean> toggle = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, enabled.get())
				.create(x, y, TOGGLE_WIDTH, BUTTON_HEIGHT, Component.translatable(key), (button, value) -> {
					setEnabled.accept(value);
					SotaTweaksConfig.save();
					if (optionsButton != null) {
						optionsButton.active = value;
					}
				});
		toggle.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
		this.addRenderableWidget(toggle);
		if (options != null) {
			this.addRenderableWidget(options);
		}
		return y + ROW_HEIGHT;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		graphics.centeredText(this.font, Component.translatable("sotatweaks.settings.hint"),
				this.width / 2, this.rowsBottom + 6, 0xFFA0A0A0);
	}

	@Override
	public void onClose() {
		SotaTweaksConfig.save();
		this.minecraft.setScreenAndShow(this.parent);
	}
}
