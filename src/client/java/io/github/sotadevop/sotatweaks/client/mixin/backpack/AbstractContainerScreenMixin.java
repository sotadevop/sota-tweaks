package io.github.sotadevop.sotatweaks.client.mixin.backpack;

import io.github.sotadevop.sotatweaks.client.backpack.BackpackPanel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backpack: makes room for the panel under the survival inventory by moving the window up, right
 * after vanilla has centered it and before anything is placed relative to it.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
	@Shadow protected int topPos;

	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;topPos:I", shift = At.Shift.AFTER))
	private void sotatweaks$roomForBackpack(CallbackInfo ci) {
		if ((Object) this instanceof InventoryScreen screen && BackpackPanel.shown()) {
			this.topPos = BackpackPanel.windowTop(screen.getMenu(), this.height, this.topPos);
		}
	}
}
