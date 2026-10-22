package io.github.sotadevop.sotatweaks.client.mixin.elytraslot;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where the inventory window starts on screen; needed to draw the elytra slot's frame. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int sotatweaks$leftPos();

	@Accessor("topPos")
	int sotatweaks$topPos();
}
