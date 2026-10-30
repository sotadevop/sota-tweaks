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
 * Main settings screen, opened from Mod Menu's "Configure" button: one row per tweak, in two
 * columns, with an on/off switch, plus an "Options..." button for the tweaks that have more settings. Hovering a switch shows
 * what the tweak does. Every change is saved at once and applies immediately.
 */
public class SotaTweaksScreen extends Screen {
	private static final int TOGGLE_WIDTH = 146;
	private static final int OPTIONS_WIDTH = 54;
	private static final int GAP = 4;
	/** Two columns of rows, so all tweaks fit on a 427 x 240 screen (GUI scale 2 at 480p). */
	private static final int COLUMN_GAP = 10;
	private static final int ROWS_PER_COLUMN = 9;
	private static final int COLUMN_WIDTH = TOGGLE_WIDTH + GAP + OPTIONS_WIDTH;
	private static final int ROW_HEIGHT = 20;
	private static final int BUTTON_HEIGHT = 20;

	private final Screen parent;
	private int rowsBottom;
	private int left;
	private int top;
	private int rowIndex;

	public SotaTweaksScreen(Screen parent) {
		super(Component.translatable("sotatweaks.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		SotaTweaksConfig config = SotaTweaksConfig.get();
		this.rowIndex = 0;
		this.left = this.width / 2 - COLUMN_WIDTH - COLUMN_GAP / 2;
		this.top = Math.min(this.height / 6 - 8, 28);

		row("sotatweaks.betamenu", () -> config.betaMenu.enabled, v -> config.betaMenu.enabled = v, BetaMenuOptionsScreen::new);
		row("sotatweaks.nodurability", () -> config.noDurability.enabled, v -> config.noDurability.enabled = v, null);
		row("sotatweaks.hunger", () -> config.hunger.enabled, v -> config.hunger.enabled = v, HungerOptionsScreen::new);
		row("sotatweaks.keepinventory", () -> config.keepInventory.enabled, v -> config.keepInventory.enabled = v, null);
		row("sotatweaks.equipmentslots", () -> config.equipmentSlots.enabled, v -> config.equipmentSlots.enabled = v,
				EquipmentSlotsOptionsScreen::new);
		row("sotatweaks.backpack", () -> config.backpack.enabled, v -> config.backpack.enabled = v,
				BackpackOptionsScreen::new);
		row("sotatweaks.magicmirror", () -> config.magicMirror.enabled, v -> config.magicMirror.enabled = v, null);
		row("sotatweaks.permanentpearl", () -> config.permanentPearl.enabled, v -> config.permanentPearl.enabled = v, null);
		row("sotatweaks.companions", () -> config.companions.enabled, v -> config.companions.enabled = v,
				CompanionsOptionsScreen::new);
		row("sotatweaks.torchkey", () -> config.torchKey.enabled, v -> config.torchKey.enabled = v, null);
		row("sotatweaks.chestsearch", () -> config.chestSearch.enabled, v -> config.chestSearch.enabled = v,
				ChestSearchOptionsScreen::new);
		row("sotatweaks.dimensionglobe", () -> config.dimensionGlobe.enabled, v -> config.dimensionGlobe.enabled = v, null);
		row("sotatweaks.whistle", () -> config.whistle.enabled, v -> config.whistle.enabled = v, null);
		row("sotatweaks.sleep", () -> config.sleep.enabled, v -> config.sleep.enabled = v, null);
		row("sotatweaks.enchanting", () -> config.enchanting.enabled, v -> config.enchanting.enabled = v, null);
		screenRow("sotatweaks.appearance", AppearanceOptionsScreen::new);
		int y = this.top + ROWS_PER_COLUMN * ROW_HEIGHT;
		this.rowsBottom = y;

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(this.width / 2 - 100, y + ROW_HEIGHT, 200, BUTTON_HEIGHT)
				.build());
	}

	/** A row that only opens a settings screen (no on/off switch), in the next free place. */
	private void screenRow(String key, Function<Screen, Screen> screen) {
		int x = this.left + (this.rowIndex / ROWS_PER_COLUMN) * (COLUMN_WIDTH + COLUMN_GAP);
		int y = this.top + (this.rowIndex % ROWS_PER_COLUMN) * ROW_HEIGHT;
		this.rowIndex++;
		Button button = Button.builder(Component.translatable("sotatweaks.settings.open", Component.translatable(key)),
						b -> this.minecraft.setScreenAndShow(screen.apply(this)))
				.bounds(x, y, TOGGLE_WIDTH, BUTTON_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable(key + ".description")))
				.build();
		this.addRenderableWidget(button);
	}

	/**
	 * Adds one tweak's row in the next free place: down the left column, then the right one.
	 *
	 * @param key           translation key of the tweak; "{key}.description" is used as the tooltip
	 * @param optionsScreen opens the tweak's own settings, or null if it has none
	 */
	private void row(String key, Supplier<Boolean> enabled, Consumer<Boolean> setEnabled,
			Function<Screen, Screen> optionsScreen) {
		int x = this.left + (this.rowIndex / ROWS_PER_COLUMN) * (COLUMN_WIDTH + COLUMN_GAP);
		int y = this.top + (this.rowIndex % ROWS_PER_COLUMN) * ROW_HEIGHT;
		this.rowIndex++;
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
