package io.github.sotadevop.sotatweaks.mixin.equipment;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Gives access to the protected addSlot, so the extra slots can be added to the inventory menu. */
@Mixin(AbstractContainerMenu.class)
public interface AbstractContainerMenuInvoker {
	@Invoker("addSlot")
	Slot sotatweaks$addSlot(Slot slot);

	@Invoker("addDataSlot")
	DataSlot sotatweaks$addDataSlot(DataSlot slot);

	@Invoker("moveItemStackTo")
	boolean sotatweaks$moveItemStackTo(ItemStack stack, int start, int end, boolean backwards);
}
