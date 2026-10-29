package io.github.sotadevop.sotatweaks.client.mixin.enchanting;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.enchanting.EnchantList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chosen enchanting: the list of enchantments beside the table (see EnchantList). */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {
	@Unique
	private final EnchantList sotatweaks$list = new EnchantList();

	private EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Unique
	private static boolean sotatweaks$on() {
		return SotaTweaksConfig.get().enchanting.enabled;
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sotatweaks$drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (sotatweaks$on()) {
			this.sotatweaks$list.draw(graphics, this.menu, this.width, this.leftPos, this.topPos, mouseX, mouseY);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$clickList(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (sotatweaks$on() && event.button() == 0 && this.sotatweaks$list.click(this.menu, event.x(), event.y())) {
			cir.setReturnValue(true);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (sotatweaks$on() && this.sotatweaks$list.scroll(mouseX, mouseY, scrollY)) {
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	/** A click on the list is not "outside the window" (which would drop the carried item). */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
		return super.hasClickedOutside(mouseX, mouseY, left, top)
				&& !(sotatweaks$on() && this.sotatweaks$list.isOverPanel(mouseX, mouseY));
	}
}
