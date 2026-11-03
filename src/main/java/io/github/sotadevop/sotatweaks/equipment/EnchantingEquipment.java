package io.github.sotadevop.sotatweaks.equipment;

import net.minecraft.world.entity.EquipmentSlot;

import java.util.List;

/** The worn slots the enchanting table shows, top to bottom (the backpack slot is left out). */
public final class EnchantingEquipment {
	public static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	public static final List<ExtraSlot> EXTRA = List.of(ExtraSlot.HEADGEAR, ExtraSlot.ELYTRA, ExtraSlot.TOTEM, ExtraSlot.LIGHT);

	private EnchantingEquipment() {
	}
}
