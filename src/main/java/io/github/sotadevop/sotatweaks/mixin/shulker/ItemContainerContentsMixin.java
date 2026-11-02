package io.github.sotadevop.sotatweaks.mixin.shulker;

import io.github.sotadevop.sotatweaks.shulker.ShulkerBoxes;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** With the shulker preview showing the slots, vanilla's text list of the contents is left out. */
@Mixin(ItemContainerContents.class)
public abstract class ItemContainerContentsMixin {
	@Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$previewInstead(Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag,
			DataComponentGetter components, CallbackInfo ci) {
		if (components instanceof ItemStack stack && ShulkerBoxes.preview(stack).isPresent()) {
			ci.cancel();
		}
	}
}
