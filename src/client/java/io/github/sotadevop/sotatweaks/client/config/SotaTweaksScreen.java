package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.Villagers.Restock;
import io.github.sotadevop.sotatweaks.client.torchkey.TorchKeyClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Main settings screen, opened from Mod Menu's "Configure" button. The tweaks are sorted into
 * categories, one tab each; a tab shows its tweaks as rows with an on/off switch and, where a tweak
 * has more settings, an "Options..." button. Hovering a row explains what it does. Every change is
 * saved at once and applies immediately.
 */
public class SotaTweaksScreen extends Screen {
	private static final int ROW_WIDTH = 262;
	private static final int OPTIONS_WIDTH = 54;
	private static final int GAP = 4;
	private static final int ROW_HEIGHT = 22;
	private static final int BUTTON_HEIGHT = 20;
	private static final int TAB_GAP = 2;
	private static final int TABS_Y = 22;
	private static final int DESCRIPTION_Y = TABS_Y + 24;
	private static final int LINE_HEIGHT = 10;

	/** The categories, in tab order. */
	private enum Category {
		INVENTORY, ITEMS, WORLD, ENCHANTING, LOOK;

		String key() {
			return "sotatweaks.category." + this.name().toLowerCase(Locale.ROOT);
		}
	}

	/** The tab shown last, so coming back from an options screen (or reopening) stays there. */
	private static Category selected = Category.INVENTORY;

	/** Opens on the n-th tab next time (screenshots in the tests). */
	public static void select(int index) {
		selected = Category.values()[index];
	}

	/** The number of tabs. */
	public static int categories() {
		return Category.values().length;
	}

	private final Screen parent;
	/** Key rows on this tab: their button, by the key they set. */
	private final java.util.Map<KeyMapping, Button> keyButtons = new java.util.LinkedHashMap<>();
	/** Set after clicking a key button: the next key press becomes that key. */
	private KeyMapping listeningFor;
	private int left;
	private int rowsTop;
	private int y;
	/** Where the hint goes, or -1 if the screen is too small for it. */
	private int hintY;

	public SotaTweaksScreen(Screen parent) {
		super(Component.translatable("sotatweaks.settings.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.listeningFor = null;
		this.keyButtons.clear();
		this.addTabs();
		this.left = this.width / 2 - ROW_WIDTH / 2;
		this.rowsTop = DESCRIPTION_Y + 2 * LINE_HEIGHT + 4;
		this.y = this.rowsTop;
		SotaTweaksConfig config = SotaTweaksConfig.get();
		switch (selected) {
			case INVENTORY -> {
				this.row("sotatweaks.backpack", () -> config.backpack.enabled, v -> config.backpack.enabled = v, BackpackOptionsScreen::new);
				this.row("sotatweaks.equipmentslots", () -> config.equipmentSlots.enabled, v -> config.equipmentSlots.enabled = v,
						EquipmentSlotsOptionsScreen::new);
				this.row("sotatweaks.chestsearch", () -> config.chestSearch.enabled, v -> config.chestSearch.enabled = v,
						ChestSearchOptionsScreen::new);
				this.keyRow("sotatweaks.torchkey", () -> config.torchKey.enabled, v -> config.torchKey.enabled = v,
						TorchKeyClient.PLACE_TORCH);
				this.row("sotatweaks.keepinventory", () -> config.keepInventory.enabled, v -> config.keepInventory.enabled = v, null);
			}
			case ITEMS -> {
				this.row("sotatweaks.nodurability", () -> config.noDurability.enabled, v -> config.noDurability.enabled = v, null);
				this.row("sotatweaks.dimensionglobe", () -> config.dimensionGlobe.enabled, v -> config.dimensionGlobe.enabled = v, null);
				this.row("sotatweaks.whistle", () -> config.whistle.enabled, v -> config.whistle.enabled = v, null);
				this.row("sotatweaks.magicmirror", () -> config.magicMirror.enabled, v -> config.magicMirror.enabled = v, null);
				this.row("sotatweaks.permanentpearl", () -> config.permanentPearl.enabled, v -> config.permanentPearl.enabled = v, null);
				this.row("sotatweaks.permarocket", () -> config.permaRocket.enabled, v -> config.permaRocket.enabled = v, null);
				this.row("sotatweaks.mapwall", () -> config.mapWall.enabled, v -> config.mapWall.enabled = v, null);
				this.row("sotatweaks.wardingstone", () -> config.wardingStone.enabled, v -> config.wardingStone.enabled = v,
						WardingStoneOptionsScreen::new);
			}
			case WORLD -> {
				this.row("sotatweaks.magnet", () -> config.magnet.enabled, v -> config.magnet.enabled = v, MagnetOptionsScreen::new);
				this.row("sotatweaks.replant", () -> config.replant.enabled, v -> config.replant.enabled = v, ReplantOptionsScreen::new);
				this.restockRow(config.villagers);
				this.row("sotatweaks.sleep", () -> config.sleep.enabled, v -> config.sleep.enabled = v, null);
				this.row("sotatweaks.linked", () -> config.linked.enabled, v -> {
					config.linked.enabled = v;
					net.minecraft.client.Minecraft.getInstance().levelRenderer.resetLevelRenderData();
				}, LinkedOptionsScreen::new);
				this.keyRow("sotatweaks.gamemodekey", () -> config.gameModeKey.enabled, v -> config.gameModeKey.enabled = v,
						io.github.sotadevop.sotatweaks.client.gamemode.GameModeKey.KEY);
				this.row("sotatweaks.hunger", () -> config.hunger.enabled, v -> config.hunger.enabled = v, HungerOptionsScreen::new);
				this.row("sotatweaks.companions", () -> config.companions.enabled, v -> config.companions.enabled = v,
						CompanionsOptionsScreen::new);
			}
			case ENCHANTING -> {
				this.row("sotatweaks.enchanting", () -> config.enchanting.enabled, v -> config.enchanting.enabled = v, null);
				this.row("sotatweaks.anvil", () -> config.anvil.enabled, v -> config.anvil.enabled = v, null);
			}
			case LOOK -> {
				this.row("sotatweaks.betamenu", () -> config.betaMenu.enabled, v -> config.betaMenu.enabled = v, BetaMenuOptionsScreen::new);
				this.row("sotatweaks.worldselect", () -> config.worldSelect.enabled, v -> config.worldSelect.enabled = v, null);
				this.screenRow("sotatweaks.appearance", AppearanceOptionsScreen::new);
			}
		}
		int doneY = Math.max(this.y + 4, this.height - 28);
		this.hintY = doneY - 11 >= this.y ? doneY - 11 : -1;
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(this.width / 2 - 100, doneY, 200, BUTTON_HEIGHT)
				.build());
	}

	/** One button per category; the open one is greyed out, like vanilla's selected tab. */
	private void addTabs() {
		Category[] categories = Category.values();
		int tabWidth = Math.min(80, (this.width - 20 - TAB_GAP * (categories.length - 1)) / categories.length);
		int x = this.width / 2 - (tabWidth * categories.length + TAB_GAP * (categories.length - 1)) / 2;
		for (Category category : categories) {
			Button tab = Button.builder(Component.translatable(category.key()), button -> {
						selected = category;
						this.rebuildWidgets();
					})
					.bounds(x, TABS_Y, tabWidth, BUTTON_HEIGHT)
					.tooltip(Tooltip.create(Component.translatable(category.key() + ".description")))
					.build();
			tab.active = category != selected;
			this.addRenderableWidget(tab);
			x += tabWidth + TAB_GAP;
		}
	}

	/** A row that only opens a settings screen (no on/off switch). */
	private void screenRow(String key, Function<Screen, Screen> screen) {
		this.addRow(Button.builder(Component.translatable("sotatweaks.settings.open", Component.translatable(key)),
						b -> this.minecraft.setScreenAndShow(screen.apply(this)))
				.bounds(this.left, this.y, ROW_WIDTH, BUTTON_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable(key + ".description")))
				.build());
	}

	/**
	 * A tweak's row: its on/off switch, plus "Options..." if it has more settings.
	 *
	 * @param key           translation key of the tweak; "{key}.description" is used as the tooltip
	 * @param optionsScreen opens the tweak's own settings, or null if it has none
	 */
	private void row(String key, Supplier<Boolean> enabled, Consumer<Boolean> setEnabled, Function<Screen, Screen> optionsScreen) {
		Button options = optionsScreen == null ? null
				: Button.builder(Component.translatable("sotatweaks.settings.options"),
								button -> this.minecraft.setScreenAndShow(optionsScreen.apply(this)))
						.bounds(this.left + ROW_WIDTH - OPTIONS_WIDTH, this.y, OPTIONS_WIDTH, BUTTON_HEIGHT)
						.build();
		this.rowWith(key, enabled, setEnabled, options);
	}

	/** A tweak's row with its own button on the right (or none), active only while the tweak is on. */
	private void rowWith(String key, Supplier<Boolean> enabled, Consumer<Boolean> setEnabled, Button side) {
		int toggleWidth = side == null ? ROW_WIDTH : ROW_WIDTH - OPTIONS_WIDTH - GAP;
		if (side != null) {
			side.active = enabled.get();
			this.addRenderableWidget(side);
		}
		CycleButton<Boolean> toggle = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, enabled.get())
				.create(this.left, this.y, toggleWidth, BUTTON_HEIGHT, Component.translatable(key), (button, value) -> {
					setEnabled.accept(value);
					SotaTweaksConfig.save();
					if (side != null) {
						side.active = value;
					}
				});
		toggle.setTooltip(Tooltip.create(Component.translatable(key + ".description")));
		this.addRow(toggle);
	}

	/**
	 * A switch with its key next to it, set like in Controls: click the button, then press a key
	 * (Escape removes it). It is the same key as in Controls, saved with the game's options.
	 */
	private void keyRow(String key, Supplier<Boolean> getter, Consumer<Boolean> setter,
			KeyMapping mapping) {
		Button button = Button.builder(Component.empty(), b -> {
					this.listeningFor = mapping;
					this.updateKeyButtons();
				})
				.bounds(this.left + ROW_WIDTH - OPTIONS_WIDTH, this.y, OPTIONS_WIDTH, BUTTON_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable(key + ".key.description")))
				.build();
		this.keyButtons.put(mapping, button);
		this.updateKeyButtons();
		this.rowWith(key, getter, setter, button);
	}

	private void updateKeyButtons() {
		this.keyButtons.forEach((mapping, button) -> {
			Component name = mapping.isUnbound() ? Component.translatable("sotatweaks.torchkey.key.none") : mapping.getTranslatedKeyMessage();
			button.setMessage(this.listeningFor == mapping
					? Component.literal("> ").append(name.copy().withStyle(ChatFormatting.YELLOW)).append(" <")
					: name);
		});
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		KeyMapping mapping = this.listeningFor;
		if (mapping == null) {
			return super.keyPressed(event);
		}
		this.listeningFor = null;
		InputConstants.Key key = event.key() == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(event);
		mapping.setKey(key);
		KeyMapping.resetMapping();
		this.minecraft.options.save();
		this.updateKeyButtons();
		return true;
	}

	/** Villager restock speed: Vanilla, Fast or Instant; the tooltip explains the chosen speed. */
	private void restockRow(SotaTweaksConfig.Villagers config) {
		String key = "sotatweaks.restock";
		CycleButton<Restock> button = CycleButton.<Restock>builder(
						speed -> Component.translatable(key + "." + speed.name().toLowerCase(Locale.ROOT)), config.restock)
				.withValues(Restock.values())
				.create(this.left, this.y, ROW_WIDTH, BUTTON_HEIGHT, Component.translatable(key), (b, value) -> {
					config.restock = value;
					SotaTweaksConfig.save();
					b.setTooltip(restockTooltip(value));
				});
		button.setTooltip(restockTooltip(config.restock));
		this.addRow(button);
	}

	private static Tooltip restockTooltip(Restock speed) {
		String key = "sotatweaks.restock";
		return Tooltip.create(Component.translatable(key + ".description").append("\n\n")
				.append(Component.translatable(key + "." + speed.name().toLowerCase(Locale.ROOT) + ".description")));
	}

	private void addRow(AbstractWidget widget) {
		this.addRenderableWidget(widget);
		this.y += ROW_HEIGHT;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
		// What the open category is about, in gray between the tabs and the rows (up to two lines).
		List<FormattedCharSequence> lines = this.font.split(Component.translatable(selected.key() + ".description"),
				Math.min(this.width - 20, ROW_WIDTH + 40));
		int lineY = DESCRIPTION_Y;
		for (FormattedCharSequence line : lines.subList(0, Math.min(2, lines.size()))) {
			graphics.centeredText(this.font, line, this.width / 2, lineY, 0xFFA0A0A0);
			lineY += LINE_HEIGHT;
		}
		if (this.hintY >= 0) {
			graphics.centeredText(this.font, Component.translatable("sotatweaks.settings.hint"), this.width / 2, this.hintY, 0xFFA0A0A0);
		}
	}

	@Override
	public void onClose() {
		SotaTweaksConfig.save();
		this.minecraft.setScreenAndShow(this.parent);
	}
}
