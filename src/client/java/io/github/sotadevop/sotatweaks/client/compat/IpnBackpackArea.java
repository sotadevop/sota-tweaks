package io.github.sotadevop.sotatweaks.client.compat;

import io.github.sotadevop.sotatweaks.backpack.BackpackSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.anti_ad.mc.ipnext.inventory.AreaType;
import org.anti_ad.mc.ipnext.inventory.ItemArea;

import java.util.ArrayList;
import java.util.List;

/**
 * Inventory Profiles Next area of the backpack slots of a menu, in slot order (see
 * IpnAreaTypesMixin). Only loaded when IPN is installed.
 */
public final class IpnBackpackArea implements AreaType {
	public static final AreaType INSTANCE = new IpnBackpackArea();

	private IpnBackpackArea() {
	}

	@Override
	public ItemArea getItemArea(AbstractContainerMenu menu, List slots) {
		List<Integer> indices = new ArrayList<>();
		for (int i = 0; i < slots.size(); i++) {
			if (slots.get(i) instanceof BackpackSlot) {
				indices.add(i);
			}
		}
		return ItemArea.Companion.invoke(slots, indices, false);
	}
}
