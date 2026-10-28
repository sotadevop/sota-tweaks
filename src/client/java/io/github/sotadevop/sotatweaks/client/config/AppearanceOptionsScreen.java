package io.github.sotadevop.sotatweaks.client.config;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.equipment.AppearanceClient;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * Appearance: what shows on the character model. Left column, the armor (hidden only in your own
 * view); right column, the gear (hidden for everyone, sent to the server at once).
 */
public class AppearanceOptionsScreen extends OptionsScreen {
	private static final int COLUMN_WIDTH = 150;
	private static final int COLUMN_GAP = 8;

	public AppearanceOptionsScreen(Screen parent) {
		super(parent, "sotatweaks.appearance");
	}

	@Override
	protected int addOptions(int x, int y) {
		SotaTweaksConfig.Appearance config = SotaTweaksConfig.get().appearance;
		int left = this.width / 2 - COLUMN_WIDTH - COLUMN_GAP / 2;
		int right = this.width / 2 + COLUMN_GAP / 2;

		int ly = y;
		ly = this.toggle(left, ly, "helmet", config.helmet, v -> config.helmet = v, false);
		ly = this.toggle(left, ly, "chestplate", config.chestplate, v -> config.chestplate = v, false);
		ly = this.toggle(left, ly, "leggings", config.leggings, v -> config.leggings = v, false);
		ly = this.toggle(left, ly, "boots", config.boots, v -> config.boots = v, false);

		int ry = y;
		ry = this.toggle(right, ry, "headgear", config.headgear, v -> config.headgear = v, true);
		ry = this.toggle(right, ry, "elytra", config.elytra, v -> config.elytra = v, true);
		ry = this.toggle(right, ry, "backpack", config.backpack, v -> config.backpack = v, true);
		ry = this.toggle(right, ry, "light", config.light, v -> config.light = v, true);
		ry = this.toggle(right, ry, "totem", config.totem, v -> config.totem = v, true);
		return Math.max(ly, ry);
	}

	/**
	 * One show/hide switch.
	 *
	 * @param gear true for gear (hidden for everyone, so the change is sent), false for armor
	 */
	private int toggle(int x, int y, String part, boolean shown, Consumer<Boolean> set, boolean gear) {
		Component label = Component.translatable("sotatweaks.appearance." + part);
		CycleButton<Boolean> button = CycleButton.booleanBuilder(
						Component.translatable("sotatweaks.appearance.shown"), Component.translatable("sotatweaks.appearance.hidden"), shown)
				.create(x, y, COLUMN_WIDTH, WIDGET_HEIGHT, label, (b, value) -> {
					set.accept(value);
					if (gear) {
						AppearanceClient.send();
					}
				});
		button.setTooltip(Tooltip.create(Component.translatable(gear ? "sotatweaks.appearance.gear.tooltip" : "sotatweaks.appearance.armor.tooltip")));
		this.addRenderableWidget(button);
		return y + ROW_HEIGHT;
	}
}
