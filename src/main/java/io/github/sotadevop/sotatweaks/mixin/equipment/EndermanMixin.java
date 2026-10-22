package io.github.sotadevop.sotatweaks.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Equipment Slots: a carved pumpkin in the headgear slot keeps Endermen calm when you look at
 * them, like one worn as a helmet.
 */
@Mixin(Enderman.class)
public abstract class EndermanMixin {
	/** Vanilla's tag for items that hide your gaze from Endermen (the carved pumpkin). */
	private static final TagKey<Item> GAZE_DISGUISE = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("gaze_disguise_equipment"));

	@ModifyReturnValue(method = "isBeingStaredBy", at = @At("RETURN"))
	private boolean sotatweaks$pumpkinHeadgear(boolean staredAt, Player player) {
		if (!staredAt) {
			return false;
		}
		ItemStack headgear = ExtraSlot.HEADGEAR.getIfEnabled(player);
		return !(headgear.is(Items.CARVED_PUMPKIN) || headgear.is(GAZE_DISGUISE));
	}
}
