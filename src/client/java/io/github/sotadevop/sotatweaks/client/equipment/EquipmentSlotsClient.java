package io.github.sotadevop.sotatweaks.client.equipment;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.EquipmentSlots.Position;
import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.client.mixin.equipment.SlotAccessor;
import io.github.sotadevop.sotatweaks.backpack.BackpackContainer;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import io.github.sotadevop.sotatweaks.equipment.GearVisibility;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlotContainer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Equipment Slots, client side: rendering data, where the slots go, and how their frames are drawn.
 *
 * <p>Frames are never drawn with fixed colors. They are copied from the inventory texture that is
 * active right now, so they look like vanilla without a resource pack and take on a pack's style
 * with one (Recolourful Containers, for example). Nothing checks for a specific pack or mod.
 *
 * <p>The shown slots are always sorted by body position: headgear, elytra, totem. In the column
 * above the offhand that is top to bottom; in the rows above the armor and in creative, left to
 * right. Switched-off empty slots are hidden and the others close up.
 */
public final class EquipmentSlotsClient {
	/**
	 * The elytra slot's item, copied into a player's render state each frame, so the wings layer can
	 * draw it. Empty when nothing should be drawn.
	 */
	public static final RenderStateDataKey<ItemStack> WINGS = RenderStateDataKey.create(() -> "sotatweaks:elytra_slot_wings");

	public static final Identifier INVENTORY_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
	public static final Identifier CREATIVE_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_inventory.png");

	/** No tint: the texture is drawn as it is. */
	private static final int WHITE = 0xFFFFFFFF;
	/** GUI textures are laid out on a 256 x 256 grid; packs with bigger images scale it up. */
	private static final int TEXTURE_GRID = 256;
	private static final int SLOT = 18;

	/** Vanilla's offhand slot: item at 77/62, frame from 76/61, 18 x 18. */
	private static final int OFFHAND_X = 77;
	private static final int OFFHAND_Y = 62;

	/** The column above the offhand has room for this many slots; with more, the row above the armor is used. */
	public static final int COLUMN_MAX = 3;

	/**
	 * Row above the armor column: a small panel sitting on the window, first slot over the helmet.
	 * Without a supported pack it is drawn like a game window; with Recolourful Containers like its
	 * armor panel, right above it (see Skin).
	 */
	private static final int RC_ARMOR_PANEL_X = 3;
	private static final int RC_ARMOR_PANEL_TOP = 3;
	/** Room the row's panel needs above the window (the larger of both styles). */
	public static final int ROW_ROOM = 2 * Skin.WINDOW.padding() + SLOT + 2;
	/** A framed column (when the texture has something above the offhand) ends this far above the offhand slot. */
	private static final int COLUMN_PANEL_GAP = 4;

	/** Creative tab: a row right of the armor slots, level with the offhand on the left. */
	private static final int CREATIVE_X = 127;
	private static final int CREATIVE_Y = 20;
	private static final int CREATIVE_PER_ROW = 3;
	private static final int CREATIVE_OFFHAND_FRAME_X = 34;
	private static final int CREATIVE_OFFHAND_FRAME_Y = 19;

	/**
	 * The piece copied for each slot of the column: the offhand slot plus 4 pixels of whatever
	 * surrounds it on the right and top, drawn 18, 36, 54 pixels higher so the surroundings
	 * continue upward. The left side is not copied: in vanilla it is the player box, and copies of
	 * it would show as black marks above the box. Its last row is left out too (it would cover the
	 * row just above the offhand); the slot frames are copied separately, complete.
	 */
	private static final int PIECE_X = OFFHAND_X - 1;
	private static final int PIECE_Y = OFFHAND_Y - 5;
	private static final int PIECE_W = SLOT + 4;
	private static final int PIECE_H = SLOT + 3;

	/** Result of the texture check, cached until the selected resource packs change. */
	private static String checkedPacks;
	private static boolean roomAboveOffhand = true;

	private EquipmentSlotsClient() {
	}

	/** The stack whose wings should be drawn on this player, or EMPTY. */
	public static ItemStack wingsFor(Player player) {
		return GearVisibility.toDraw(player, ExtraSlot.ELYTRA);
	}

	/**
	 * The headgear this player wears, or EMPTY; for its effects, like the pumpkin overlay, which
	 * stay when the headgear is hidden on the model.
	 */
	public static ItemStack headgearFor(Player player) {
		return ExtraSlot.HEADGEAR.getIfEnabled(player);
	}

	/**
	 * For renderers: the armor piece to draw for a slot. On the head that is the headgear if the
	 * player wears one and shows it. Armor pieces the local player hid in Appearance are not drawn,
	 * but only in their own view: other players' models are never changed here.
	 */
	public static ItemStack headItemToDraw(LivingEntity entity, EquipmentSlot slot, ItemStack worn) {
		if (!(entity instanceof Player player)) {
			return worn;
		}
		if (slot == EquipmentSlot.HEAD) {
			ItemStack headgear = GearVisibility.toDraw(player, ExtraSlot.HEADGEAR);
			if (!headgear.isEmpty()) {
				return headgear;
			}
		}
		return player == Minecraft.getInstance().player && AppearanceClient.armorHidden(slot) ? ItemStack.EMPTY : worn;
	}

	/** Which extra slot a menu slot is, or null. Works for the slots and creative's wrappers. */
	public static ExtraSlot typeOf(Slot slot) {
		return slot.container instanceof ExtraSlotContainer container ? container.slot() : null;
	}

	/** The menu's shown extra slots, in body order. */
	public static List<Slot> shownSlots(AbstractContainerMenu menu) {
		List<Slot> shown = new ArrayList<>();
		for (Slot slot : menu.slots) {
			if (typeOf(slot) != null && slot.isActive()) {
				shown.add(slot);
			}
		}
		shown.sort(Comparator.comparingInt(slot -> typeOf(slot).ordinal()));
		return shown;
	}

	/**
	 * The layout to use now: the setting, or for AUTO what the active inventory texture allows.
	 * Recolourful Containers draws its crafting area above the offhand, so with it the slots always
	 * form the row above the armor.
	 */
	public static Position layout() {
		if (Skin.get().recolourful()) {
			return Position.ABOVE_ARMOR;
		}
		Position chosen = SotaTweaksConfig.get().equipmentSlots.position;
		if (chosen != Position.AUTO) {
			return chosen;
		}
		return roomAboveOffhand() ? Position.NEXT_TO_OFFHAND : Position.ABOVE_ARMOR;
	}

	/**
	 * Whether the shown slots go in the column above the offhand: that layout is chosen and they
	 * fit there. Otherwise they form the row above the armor.
	 */
	public static boolean useColumn(List<Slot> shown) {
		return layout() == Position.NEXT_TO_OFFHAND && shown.size() <= COLUMN_MAX;
	}

	/** Whether the survival inventory shows a row of extra slots above the armor (outside the window). */
	public static boolean usesRowAboveArmor(AbstractContainerMenu menu) {
		List<Slot> shown = shownSlots(menu);
		return !shown.isEmpty() && !useColumn(shown);
	}

	/** Right edge of the row above the armor relative to the window, or 0 without that row. */
	public static int rowRight(AbstractContainerMenu menu) {
		if (!usesRowAboveArmor(menu)) {
			return 0;
		}
		int[] panel = rowPanel(shownSlots(menu).size());
		return panel[0] + panel[2];
	}

	/** Top of the framed column above the offhand, relative to the window. */
	private static int columnPanelTop(int count) {
		return OFFHAND_Y - 1 - COLUMN_PANEL_GAP - columnHeight(count);
	}

	private static int columnHeight(int count) {
		return 2 * Skin.WINDOW.padding() + SLOT * count;
	}

	/** The row's panel relative to the window: x, y, width, height. */
	private static int[] rowPanel(int count) {
		Skin skin = Skin.get();
		int padding = skin.panelStyle().padding();
		int width = 2 * padding + SLOT * count;
		int height = 2 * padding + SLOT;
		if (skin.recolourful()) {
			return new int[] {RC_ARMOR_PANEL_X, RC_ARMOR_PANEL_TOP - 1 - height, width, height};
		}
		return new int[] {0, -height, width, height};
	}

	/** Places the shown slots of the survival inventory for the current layout. */
	public static void placeSurvival(AbstractContainerMenu menu) {
		List<Slot> shown = shownSlots(menu);
		boolean column = useColumn(shown);
		boolean framed = !roomAboveOffhand();
		for (int i = 0; i < shown.size(); i++) {
			SlotAccessor slot = (SlotAccessor) shown.get(i);
			if (column && framed) {
				slot.sotatweaks$setX(OFFHAND_X);
				slot.sotatweaks$setY(columnPanelTop(shown.size()) + Skin.WINDOW.padding() + 1 + SLOT * i);
			} else if (column) {
				slot.sotatweaks$setX(OFFHAND_X);
				slot.sotatweaks$setY(OFFHAND_Y - SLOT * (shown.size() - i));
			} else {
				int[] panel = rowPanel(shown.size());
				int padding = Skin.get().panelStyle().padding();
				slot.sotatweaks$setX(panel[0] + padding + 1 + SLOT * i);
				slot.sotatweaks$setY(panel[1] + padding + 1);
			}
		}
	}

	/**
	 * Places the shown slots in the creative inventory tab: rows of up to three, centered on the
	 * offhand's height (the tab has room for three side by side).
	 */
	public static void placeCreative(AbstractContainerMenu menu) {
		// The backpack panel only exists in the survival inventory; its slots are moved away here.
		for (Slot slot : menu.slots) {
			if (slot.container instanceof BackpackContainer) {
				((SlotAccessor) slot).sotatweaks$setX(-2000);
				((SlotAccessor) slot).sotatweaks$setY(-2000);
			}
		}
		List<Slot> shown = shownSlots(menu);
		int rows = (shown.size() + CREATIVE_PER_ROW - 1) / CREATIVE_PER_ROW;
		int top = CREATIVE_Y - SLOT * (rows - 1) / 2;
		for (int i = 0; i < shown.size(); i++) {
			((SlotAccessor) shown.get(i)).sotatweaks$setX(CREATIVE_X + SLOT * (i % CREATIVE_PER_ROW));
			((SlotAccessor) shown.get(i)).sotatweaks$setY(top + SLOT * (i / CREATIVE_PER_ROW));
		}
	}

	/**
	 * Whether the inventory texture is empty above the offhand slot, for the whole column: every
	 * pixel of that area the same, fully opaque color. True for vanilla; false for packs that draw
	 * something there (Recolourful Containers has its crafting table art and see-through gaps).
	 */
	private static boolean roomAboveOffhand() {
		Minecraft minecraft = Minecraft.getInstance();
		String packs = String.join(",", minecraft.getResourcePackRepository().getSelectedIds());
		if (packs.equals(checkedPacks)) {
			return roomAboveOffhand;
		}
		checkedPacks = packs;
		roomAboveOffhand = true;
		Optional<Resource> resource = minecraft.getResourceManager().getResource(INVENTORY_TEXTURE);
		if (resource.isEmpty()) {
			return true;
		}
		try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
			int scale = Math.max(1, image.getWidth() / TEXTURE_GRID);
			int left = (OFFHAND_X - 1) * scale;
			int top = (OFFHAND_Y - 1 - SLOT * COLUMN_MAX) * scale;
			int bottom = (OFFHAND_Y - 1) * scale;
			int first = image.getPixel(left, top);
			boolean free = (first >>> 24) == 0xFF;
			for (int y = top; free && y < bottom; y++) {
				for (int x = left; x < left + SLOT * scale; x++) {
					if (image.getPixel(x, y) != first) {
						free = false;
						break;
					}
				}
			}
			roomAboveOffhand = free;
		} catch (Exception e) {
			SotaTweaks.LOGGER.warn("Could not inspect {}, placing the extra slots above the offhand", INVENTORY_TEXTURE, e);
		}
		return roomAboveOffhand;
	}

	/** Draws the frames of the shown slots in the survival inventory, for their current positions. */
	public static void drawSurvivalFrames(GuiGraphicsExtractor graphics, int left, int top, List<Slot> shown) {
		if (shown.isEmpty()) {
			return;
		}
		Skin skin = Skin.get();
		if (!useColumn(shown)) {
			int[] panel = rowPanel(shown.size());
			skin.panel(graphics, left + panel[0], top + panel[1], panel[2], panel[3]);
			for (Slot slot : shown) {
				skin.slot(graphics, left + slot.x - 1, top + slot.y - 1);
			}
		} else if (!roomAboveOffhand()) {
			int padding = Skin.WINDOW.padding();
			skin.window(graphics, left + OFFHAND_X - 1 - padding, top + columnPanelTop(shown.size()), 2 * padding + SLOT,
					columnHeight(shown.size()));
			for (Slot slot : shown) {
				skin.slot(graphics, left + slot.x - 1, top + slot.y - 1);
			}
		} else {
			for (int k = 1; k <= shown.size(); k++) {
				graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_TEXTURE, left + PIECE_X, top + PIECE_Y - SLOT * k,
						PIECE_X, PIECE_Y, PIECE_W, PIECE_H, TEXTURE_GRID, TEXTURE_GRID, WHITE);
			}
			for (Slot slot : shown) {
				graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_TEXTURE, left + slot.x - 1, top + slot.y - 1,
						OFFHAND_X - 1, OFFHAND_Y - 1, SLOT, SLOT, TEXTURE_GRID, TEXTURE_GRID, WHITE);
			}
		}
	}

	/** Draws the frames in the creative inventory tab: copies of that tab's offhand frame. */
	public static void drawCreativeFrames(GuiGraphicsExtractor graphics, int left, int top, List<Slot> shown) {
		for (Slot slot : shown) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, CREATIVE_TEXTURE, left + slot.x - 1, top + slot.y - 1,
					CREATIVE_OFFHAND_FRAME_X, CREATIVE_OFFHAND_FRAME_Y, SLOT, SLOT, TEXTURE_GRID, TEXTURE_GRID, WHITE);
		}
	}

	/** Whether a mouse position is over one of the shown slots (relative to the window). */
	public static boolean isOverShownSlot(List<Slot> shown, double x, double y) {
		for (Slot slot : shown) {
			double dx = x - slot.x;
			double dy = y - slot.y;
			if (dx >= -1 && dx < 17 && dy >= -1 && dy < 17) {
				return true;
			}
		}
		return false;
	}
}
