package io.github.sotadevop.sotatweaks.client.chestsearch;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Locale;

/**
 * Chest Search: a search field above chest-like screens. Items in the container that
 * don't match are dimmed; the player's own inventory below is left alone.
 *
 * <p>Purely client-side drawing: nothing is sent to the server, so it also works on servers
 * without the mod, and it does not interfere with mods that handle clicks (Mouse Tweaks).
 */
public final class ChestSearch {
	private static final int FIELD_WIDTH = 90;
	private static final int FIELD_HEIGHT = 12;
	/** The square "x" button right of the field. */
	private static final int CLEAR_SIZE = 12;
	/** Space between the field and the window. */
	private static final int GAP = 2;
	/** Black at 75%: dimmed slots still show what is in them. */
	private static final int DIM = 0xC0000000;
	/** Nested containers are searched this deep (a bundle in a shulker box, but no further). */
	private static final int MAX_DEPTH = 2;

	/** The last search text, for the "Remember search" option. Only kept while the game runs. */
	private static String remembered = "";

	private ChestSearch() {
	}

	/** Chests, trapped chests, barrels, the ender chest (all ContainerScreen), shulker boxes and the inventory. */
	public static boolean appliesTo(Screen screen) {
		return SotaTweaksConfig.get().chestSearch.enabled
				&& (screen instanceof ContainerScreen || screen instanceof ShulkerBoxScreen || isInventory(screen));
	}

	/** The survival inventory: there the search looks through the inventory and the backpack. */
	public static boolean isInventory(Screen screen) {
		return screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
	}

	/**
	 * The field in the survival inventory: above the window's right part, next to the row of
	 * equipment slots above the armor if there is one (above that row if the space next to it is too
	 * narrow).
	 */
	public static EditBox createInventoryField(Font font, AbstractContainerMenu menu, int left, int top, int imageWidth) {
		EditBox field = createField(font, left, top);
		placeInventoryField(field, null, menu, left, top, imageWidth);
		return field;
	}

	/**
	 * Puts the inventory's field (and its "x") where it belongs for the window's current position.
	 * Called every frame: opening the recipe book moves the window sideways without rebuilding the
	 * screen, and the equipment row above the armor can grow when a slot unlocks.
	 */
	public static void placeInventoryField(EditBox field, Button clear, AbstractContainerMenu menu, int left, int top, int imageWidth) {
		int rowRight = io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient.rowRight(menu);
		int width = Math.min(FIELD_WIDTH, imageWidth - rowRight - 2 * GAP - CLEAR_SIZE - GAP);
		int x = left + imageWidth - width - GAP - CLEAR_SIZE;
		int y = top - FIELD_HEIGHT - GAP;
		if (width < 50) {
			width = FIELD_WIDTH;
			x = left;
			y = top - io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient.ROW_ROOM - FIELD_HEIGHT - GAP;
		}
		field.setRectangle(width, FIELD_HEIGHT, x, y);
		if (clear != null) {
			clear.setPosition(x + width + GAP, y);
		}
	}

	/**
	 * Creates the field just above the window's top left corner, outside the window, so it never
	 * covers the title or buttons other mods put in the title row (Inventory Profiles Next's sort
	 * buttons, for example). Without room above (a large chest on a very small screen), it goes to
	 * the left of the window instead.
	 *
	 * @param left the window's left edge on screen
	 * @param top  the window's top edge on screen
	 */
	public static EditBox createField(Font font, int left, int top) {
		int x = left;
		int y = top - FIELD_HEIGHT - GAP;
		if (y < 0) {
			x = Math.max(0, left - FIELD_WIDTH - GAP - CLEAR_SIZE - GAP);
			y = top;
		}
		EditBox field = new EditBox(font, x, y, FIELD_WIDTH, FIELD_HEIGHT, Component.translatable("sotatweaks.chestsearch"));
		field.setMaxLength(50);
		field.setHint(Component.translatable("sotatweaks.chestsearch.hint"));
		if (SotaTweaksConfig.get().chestSearch.remember) {
			field.setValue(remembered);
		}
		field.setResponder(text -> remembered = text);
		return field;
	}

	/**
	 * The "x" button right of the field: empties it. Only shown while there is text. Also takes over
	 * the field's change listener, to show and hide itself and to remember the text.
	 */
	public static Button createClearButton(EditBox field) {
		Button clear = Button.builder(Component.literal("x"), button -> field.setValue(""))
				.bounds(field.getX() + field.getWidth() + GAP, field.getY(), CLEAR_SIZE, CLEAR_SIZE)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.chestsearch.clear")))
				.build();
		clear.visible = !field.getValue().isEmpty();
		field.setResponder(text -> {
			remembered = text;
			clear.visible = !text.isEmpty();
		});
		return clear;
	}

	/**
	 * Dims the slots that don't match: the container's in chests, the inventory's and the backpack's
	 * in the inventory screen. Called with the pose already moved to the window.
	 */
	public static void dimNonMatching(GuiGraphicsExtractor graphics, AbstractContainerMenu menu, EditBox field, boolean inventory) {
		String query = field.getValue().trim().toLowerCase(Locale.ROOT);
		if (query.isEmpty()) {
			return;
		}
		// Items are drawn on their own layer; the next stratum is drawn on top of them.
		graphics.nextStratum();
		for (Slot slot : menu.slots) {
			boolean own = slot.container instanceof Inventory inv ? slot.getContainerSlot() < 36
					: slot instanceof io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
			boolean searched = inventory ? own : !(slot.container instanceof Inventory) && !(slot instanceof io.github.sotadevop.sotatweaks.backpack.BackpackSlot);
			if (!searched || !slot.isActive()) {
				continue;
			}
			if (!matches(slot.getItem(), query, 0)) {
				graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, DIM);
			}
		}
	}

	/**
	 * Whether an item matches the lower-case query: its name (or custom name), optionally its
	 * enchantments, and optionally what is stored inside it.
	 */
	public static boolean matches(ItemStack stack, String query, int depth) {
		if (stack.isEmpty()) {
			return false;
		}
		if (contains(stack.getHoverName(), query) || contains(stack.getItem().getName(stack), query)) {
			return true;
		}
		SotaTweaksConfig.ChestSearch config = SotaTweaksConfig.get().chestSearch;
		if (config.matchEnchantments) {
			for (Object2IntMap.Entry<Holder<Enchantment>> entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
				if (contains(entry.getKey().value().description(), query)) {
					return true;
				}
			}
		}
		if (config.searchInside && depth < MAX_DEPTH) {
			ItemContainerContents container = stack.get(DataComponents.CONTAINER);
			if (container != null && container.nonEmptyItemCopyStream().anyMatch(inner -> matches(inner, query, depth + 1))) {
				return true;
			}
			BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
			if (bundle != null && bundle.items().stream().anyMatch(inner -> matches(inner.create(), query, depth + 1))) {
				return true;
			}
		}
		return false;
	}

	private static boolean contains(Component text, String query) {
		return text.getString().toLowerCase(Locale.ROOT).contains(query);
	}
}
