package io.github.sotadevop.sotatweaks.shulker;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.Optional;

/**
 * Shulker boxes without placing them: right-click in the air with one in hand, or right-click one
 * in the inventory screen, and it opens like a placed box. What you put in is written straight into
 * the item. The tooltip can show the contents as slots ({@link Preview}).
 */
public final class ShulkerBoxes {
	public static final int SIZE = 27;

	private ShulkerBoxes() {
	}

	/** Sent when a box in the inventory screen is right-clicked; slot is the inventory index (0 to 40). */
	public record OpenPayload(int slot) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "open_shulker"));
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC =
				ByteBufCodecs.VAR_INT.map(OpenPayload::new, OpenPayload::slot).cast();

		@Override
		public Type<OpenPayload> type() {
			return TYPE;
		}
	}

	/** The contents shown in a box's tooltip, in slot order; color is null for the undyed box. */
	public record Preview(NonNullList<ItemStack> items, DyeColor color) implements net.minecraft.world.inventory.tooltip.TooltipComponent {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			// Only from the player's own inventory screen, with nothing on the cursor.
			if (player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty()) {
				open(player, payload.slot());
			}
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!canOpen(player.getItemInHand(hand)) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				open(serverPlayer, hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND);
			}
			return InteractionResult.SUCCESS;
		});
	}

	public static boolean isBox(ItemStack stack) {
		return stack.is(ItemTags.SHULKER_BOXES);
	}

	/** Whether this stack can be opened without placing it (the tweak and its option are on). */
	public static boolean canOpen(ItemStack stack) {
		SotaTweaksConfig.ShulkerBoxes config = SotaTweaksConfig.get().shulkerBoxes;
		return config.enabled && config.openAnywhere && isBox(stack) && stack.getCount() == 1;
	}

	/** Opens the box in the given inventory slot, if there is one. */
	public static void open(ServerPlayer player, int slot) {
		if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
			return;
		}
		ItemStack box = player.getInventory().getItem(slot);
		if (!canOpen(box)) {
			return;
		}
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new HeldShulkerMenu(id, inventory, slot), box.getHoverName()));
		player.level().playSound(null, player.blockPosition(), SoundEvents.SHULKER_BOX_OPEN, SoundSource.BLOCKS, 0.5f,
				player.level().getRandom().nextFloat() * 0.1f + 0.9f);
	}

	/** The tooltip's contents grid for a filled box, if the preview is on. */
	public static Optional<Preview> preview(ItemStack stack) {
		SotaTweaksConfig.ShulkerBoxes config = SotaTweaksConfig.get().shulkerBoxes;
		if (!config.enabled || !config.preview || !isBox(stack)) {
			return Optional.empty();
		}
		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (contents == null || contents.equals(ItemContainerContents.EMPTY)) {
			return Optional.empty();
		}
		NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		contents.copyInto(items);
		DyeColor color = stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock block ? block.getColor() : null;
		return Optional.of(new Preview(items, color));
	}
}
