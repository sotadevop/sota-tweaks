package io.github.sotadevop.sotatweaks.shulker;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The screen of a shulker box opened from the inventory (server side). The client sees a normal
 * shulker box screen. The open box itself can't be picked up, moved, swapped or dropped while it is
 * open (that could duplicate its contents), and the screen closes if the box leaves its slot.
 */
public class HeldShulkerMenu extends ShulkerBoxMenu {
	private final ItemStack box;
	private final int sourceSlot;

	HeldShulkerMenu(int id, Inventory inventory, int sourceSlot) {
		this(id, inventory, sourceSlot, inventory.getItem(sourceSlot));
	}

	private HeldShulkerMenu(int id, Inventory inventory, int sourceSlot, ItemStack box) {
		super(id, inventory, new BoxContainer(box));
		this.box = box;
		this.sourceSlot = sourceSlot;
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput input, Player player) {
		boolean onBox = slotId >= 0 && slotId < this.slots.size() && this.slots.get(slotId).getItem() == this.box;
		boolean swapsBox = input == ContainerInput.SWAP && button >= 0 && button < player.getInventory().getContainerSize()
				&& player.getInventory().getItem(button) == this.box;
		if (!onBox && !swapsBox) {
			super.clicked(slotId, button, input, player);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return !this.box.isEmpty() && player.getInventory().getItem(this.sourceSlot) == this.box;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (!player.level().isClientSide()) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.SHULKER_BOX_CLOSE, SoundSource.BLOCKS, 0.5f,
					player.level().getRandom().nextFloat() * 0.1f + 0.9f);
		}
	}

	/** 27 slots read from the item, written back into it on every change. */
	private static final class BoxContainer extends SimpleContainer {
		private final ItemStack box;

		BoxContainer(ItemStack box) {
			super(ShulkerBoxes.SIZE);
			this.box = box;
			ItemContainerContents contents = box.get(DataComponents.CONTAINER);
			if (contents != null) {
				contents.copyInto(this.getItems());
			}
		}

		@Override
		public void setChanged() {
			super.setChanged();
			this.box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.getItems()));
		}
	}
}
