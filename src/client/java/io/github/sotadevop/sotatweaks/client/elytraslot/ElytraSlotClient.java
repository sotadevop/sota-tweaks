package io.github.sotadevop.sotatweaks.client.elytraslot;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.ElytraSlot.Position;
import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlot;
import io.github.sotadevop.sotatweaks.elytraslot.ElytraSlotContainer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.io.InputStream;
import java.util.Optional;

/**
 * Elytra Slot, client side: rendering data, where the slot goes, and how its frame is drawn.
 *
 * <p>The frame is never drawn with fixed colors. It is copied from the inventory texture that is
 * active right now, so it looks like vanilla without a resource pack and takes on a pack's style
 * with one (Recolourful Containers, for example). Nothing checks for a specific pack or mod.
 */
public final class ElytraSlotClient {
	/**
	 * The elytra slot's item, copied into a player's render state each frame, so the wings layer can
	 * draw it. Empty when nothing should be drawn.
	 */
	public static final RenderStateDataKey<ItemStack> WINGS = RenderStateDataKey.create(() -> "sotatweaks:elytra_slot_wings");

	public static final Identifier INVENTORY_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
	public static final Identifier CREATIVE_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_inventory.png");
	/** The game's plain slot frame. Vanilla ships it, and resource packs restyle it. */
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");

	/** No tint: the texture is drawn as it is. */
	private static final int WHITE = 0xFFFFFFFF;

	/** GUI textures are laid out on a 256 x 256 grid; packs with bigger images scale it up. */
	private static final int TEXTURE_GRID = 256;

	/** Vanilla's offhand slot: item at 77/62, frame from 76/61, 18 x 18. */
	private static final int OFFHAND_X = 77;
	private static final int OFFHAND_Y = 62;

	/** Slot positions (where the item is drawn) for the two layouts. */
	public static final int NEXT_TO_OFFHAND_X = OFFHAND_X;
	public static final int NEXT_TO_OFFHAND_Y = OFFHAND_Y - 18;
	public static final int ABOVE_ARMOR_X = 8;
	public static final int ABOVE_ARMOR_Y = -19;

	/**
	 * The piece copied for the next-to-offhand layout: the offhand slot plus 4 pixels of whatever
	 * surrounds it on the left, right and top (vanilla: plain background; Recolourful Containers:
	 * the rounded panel around the offhand). Drawn 18 pixels higher, it continues that surrounding
	 * upward, so the elytra slot looks like part of the texture. Its last row is left out: there it
	 * would cover the row just above the offhand, which in vanilla is the player box's border. The
	 * slot frame itself is copied separately, complete.
	 */
	private static final int PIECE_X = OFFHAND_X - 5;
	private static final int PIECE_Y = OFFHAND_Y - 5;
	private static final int PIECE_W = 18 + 8;
	private static final int PIECE_H = 18 + 3;

	/** The creative tab's offhand slot frame, copied next to the right armor column. */
	private static final int CREATIVE_OFFHAND_FRAME_X = 34;
	private static final int CREATIVE_OFFHAND_FRAME_Y = 19;

	/** Result of the texture check, cached until the selected resource packs change. */
	private static String checkedPacks;
	private static boolean roomNextToOffhand = true;

	private ElytraSlotClient() {
	}

	/** The stack whose wings should be drawn on this player, or EMPTY. */
	public static ItemStack wingsFor(Player player) {
		return ElytraSlot.enabled() ? ElytraSlot.get(player) : ItemStack.EMPTY;
	}

	/** The menu's elytra slot if it is currently shown, else null. */
	public static Slot activeSlot(AbstractContainerMenu menu) {
		for (int i = menu.slots.size() - 1; i >= 0; i--) {
			Slot slot = menu.slots.get(i);
			// In survival this is the ElytraInventorySlot; in creative a vanilla wrapper around it.
			if (slot.container instanceof ElytraSlotContainer) {
				return slot.isActive() ? slot : null;
			}
		}
		return null;
	}

	/** The layout to use now: the setting, or for AUTO what the active inventory texture allows. */
	public static Position layout() {
		Position chosen = SotaTweaksConfig.get().elytraSlot.position;
		if (chosen != Position.AUTO) {
			return chosen;
		}
		return roomNextToOffhand() ? Position.NEXT_TO_OFFHAND : Position.ABOVE_ARMOR;
	}

	/**
	 * Whether the inventory texture is empty above the offhand slot: every pixel of that 18 x 18
	 * area the same, fully opaque color. True for vanilla; false for packs that draw something there
	 * (Recolourful Containers has its crafting table art and see-through gaps there).
	 */
	private static boolean roomNextToOffhand() {
		Minecraft minecraft = Minecraft.getInstance();
		String packs = String.join(",", minecraft.getResourcePackRepository().getSelectedIds());
		if (packs.equals(checkedPacks)) {
			return roomNextToOffhand;
		}
		checkedPacks = packs;
		roomNextToOffhand = true;
		Optional<Resource> resource = minecraft.getResourceManager().getResource(INVENTORY_TEXTURE);
		if (resource.isEmpty()) {
			return true;
		}
		try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
			int scale = Math.max(1, image.getWidth() / TEXTURE_GRID);
			int left = (NEXT_TO_OFFHAND_X - 1) * scale;
			int top = (NEXT_TO_OFFHAND_Y - 1) * scale;
			int size = 18 * scale;
			int first = image.getPixel(left, top);
			boolean free = (first >>> 24) == 0xFF;
			for (int y = top; free && y < top + size; y++) {
				for (int x = left; x < left + size; x++) {
					if (image.getPixel(x, y) != first) {
						free = false;
						break;
					}
				}
			}
			roomNextToOffhand = free;
		} catch (Exception e) {
			SotaTweaks.LOGGER.warn("Could not inspect {}, placing the elytra slot next to the offhand", INVENTORY_TEXTURE, e);
		}
		return roomNextToOffhand;
	}

	/** Draws the slot's frame in the survival inventory, for the slot's current position. */
	public static void drawSurvivalFrame(GuiGraphicsExtractor graphics, int left, int top, Slot slot) {
		if (slot.x == NEXT_TO_OFFHAND_X && slot.y == NEXT_TO_OFFHAND_Y) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_TEXTURE,
					left + PIECE_X, top + PIECE_Y - 18, PIECE_X, PIECE_Y, PIECE_W, PIECE_H, TEXTURE_GRID, TEXTURE_GRID, WHITE);
			graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_TEXTURE,
					left + slot.x - 1, top + slot.y - 1, OFFHAND_X - 1, OFFHAND_Y - 1, 18, 18, TEXTURE_GRID, TEXTURE_GRID, WHITE);
		} else {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, left + slot.x - 1, top + slot.y - 1, 18, 18);
		}
	}

	/** Draws the slot's frame in the creative inventory tab: a copy of that tab's offhand frame. */
	public static void drawCreativeFrame(GuiGraphicsExtractor graphics, int left, int top, int slotX, int slotY) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, CREATIVE_TEXTURE, left + slotX - 1, top + slotY - 1,
				CREATIVE_OFFHAND_FRAME_X, CREATIVE_OFFHAND_FRAME_Y, 18, 18, TEXTURE_GRID, TEXTURE_GRID, WHITE);
	}
}
