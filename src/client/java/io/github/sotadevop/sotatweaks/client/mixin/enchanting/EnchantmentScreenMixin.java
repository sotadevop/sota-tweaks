package io.github.sotadevop.sotatweaks.client.mixin.enchanting;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.enchanting.EnchantList;
import io.github.sotadevop.sotatweaks.client.enchanting.EnchantListScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chosen enchanting: the list of enchantments beside the table (see EnchantList). */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> implements EnchantListScreen {
	@Unique
	private final EnchantList sotatweaks$list = new EnchantList();

	@Override
	public EnchantList sotatweaks$enchantList() {
		return this.sotatweaks$list;
	}

	private EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Unique
	private static boolean sotatweaks$on() {
		return SotaTweaksConfig.get().enchanting.enabled;
	}

	/** The armor and equipment slots with the character, left of the window (see EquipmentPanel). */
	@Inject(method = "extractBackground", at = @At("HEAD"))
	private void sotatweaks$drawEquipment(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		io.github.sotadevop.sotatweaks.client.enchanting.EquipmentPanel.place(this.menu);
		io.github.sotadevop.sotatweaks.client.enchanting.EquipmentPanel.draw(graphics, this.menu, this.leftPos, this.topPos, mouseX, mouseY);
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void sotatweaks$drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (sotatweaks$on()) {
			this.sotatweaks$list.draw(graphics, this.menu, this.width, this.leftPos, this.topPos, mouseX, mouseY);
		}
	}

	@Override
	public boolean sotatweaks$press(double mouseX, double mouseY, int button) {
		return sotatweaks$on() && this.sotatweaks$list.press(this.menu, this.leftPos, this.topPos, mouseX, mouseY, button);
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
				&& !(sotatweaks$on() && this.sotatweaks$list.isOverPanel(mouseX, mouseY))
				&& !io.github.sotadevop.sotatweaks.client.enchanting.EquipmentPanel.isOver(mouseX - left, mouseY - top);
	}
}
