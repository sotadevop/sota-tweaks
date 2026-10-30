package io.github.sotadevop.sotatweaks.torchkey;

import io.github.sotadevop.sotatweaks.backpack.Backpack;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Torch Key: places a torch where the player looks, taken from the inventory, without switching
 * the held item. The client only says "the key was pressed"; everything else happens here.
 *
 * <p>The light slot is not part of the inventory (it is a data attachment), so its torch is never
 * used, even when it is the last one the player has.
 */
public final class TorchKey {
	/** Torches the key places (sotatweaks:torch_key): torch, soul torch, copper torch. */
	public static final TagKey<Item> TORCHES = TagKey.create(Registries.ITEM,
			Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "torch_key"));

	/** Hotbar 0-8 and main inventory 9-35; armor (36-39) is skipped. */
	private static final int MAIN_INVENTORY_END = 36;

	private TorchKey() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(PlaceTorchPayload.TYPE, PlaceTorchPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PlaceTorchPayload.TYPE, (payload, context) -> place(context.player()));
	}

	/** Places one torch for the player, if the tweak is on, they look at a block and have a torch. */
	public static boolean place(ServerPlayer player) {
		if (!SotaTweaksConfig.get().torchKey.enabled || player.isSpectator() || !player.mayBuild()) {
			return false;
		}
		// The same reach check as a normal right-click: the player's block interaction range.
		HitResult hit = player.pick(player.blockInteractionRange(), 1f, false);
		if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
			return false;
		}
		ItemStack torch = findTorch(player.getInventory());
		boolean fromBackpack = false;
		if (torch.isEmpty()) {
			torch = Backpack.find(player, stack -> stack.is(TORCHES));
			fromBackpack = !torch.isEmpty();
		}
		if (torch.isEmpty()) {
			player.sendOverlayMessage(Component.translatable("sotatweaks.torchkey.none"));
			return false;
		}
		if (!player.mayUseItemAt(blockHit.getBlockPos(), blockHit.getDirection(), torch)
				|| !player.level().mayInteract(player, blockHit.getBlockPos())) {
			return false;
		}
		// BlockItem.place picks the wall or standing torch, plays the sound, triggers advancements and
		// takes one from this exact stack (not in creative). The hand only matters for those triggers.
		BlockPlaceContext context = new BlockPlaceContext(player.level(), player, InteractionHand.MAIN_HAND, torch, blockHit);
		if (!((BlockItem) torch.getItem()).place(context).consumesAction()) {
			return false;
		}
		if (fromBackpack) {
			Backpack.changed(player);
		}
		playPlaceSoundFor(player, context.getClickedPos());
		player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		return true;
	}

	/**
	 * BlockItem.place plays the place sound for everyone except the placing player, because on a
	 * normal right-click that player's client already played it. Here the client didn't place
	 * anything itself, so the sound is sent to that player too, with vanilla's volume and pitch.
	 */
	private static void playPlaceSoundFor(ServerPlayer player, BlockPos pos) {
		BlockState state = player.level().getBlockState(pos);
		SoundType sound = state.getSoundType();
		player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.getPlaceSound()),
				SoundSource.BLOCKS, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				(sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f, player.getRandom().nextLong()));
	}

	/**
	 * The first torch stack in the inventory: the held item first, then the hotbar, the rest of the
	 * inventory and the offhand. EMPTY if there is none.
	 */
	static ItemStack findTorch(Inventory inventory) {
		ItemStack selected = inventory.getSelectedItem();
		if (isTorch(selected)) {
			return selected;
		}
		for (int i = 0; i < MAIN_INVENTORY_END; i++) {
			ItemStack stack = inventory.getItem(i);
			if (isTorch(stack)) {
				return stack;
			}
		}
		ItemStack offhand = inventory.getItem(Inventory.SLOT_OFFHAND);
		return isTorch(offhand) ? offhand : ItemStack.EMPTY;
	}

	private static boolean isTorch(ItemStack stack) {
		return !stack.isEmpty() && stack.is(TORCHES) && stack.getItem() instanceof BlockItem;
	}
}
