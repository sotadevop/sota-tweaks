package io.github.sotadevop.sotatweaks.mixin.equipment;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Gives access to the protected addSlot, so the extra slots can be added to the inventory menu. */
@Mixin(AbstractContainerMenu.class)
public interface AbstractContainerMenuInvoker {
	@Invoker("addSlot")
	Slot sotatweaks$addSlot(Slot slot);
}
