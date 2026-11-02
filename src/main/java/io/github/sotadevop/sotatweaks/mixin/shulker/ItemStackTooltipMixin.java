package io.github.sotadevop.sotatweaks.mixin.shulker;

import io.github.sotadevop.sotatweaks.shulker.ShulkerBoxes;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TooltipProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** With the shulker preview showing the slots, vanilla's text list of the contents is left out. */
@Mixin(ItemStack.class)
public abstract class ItemStackTooltipMixin {
	@Inject(method = "addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/component/TooltipProvider$Getter;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V",
			at = @At("HEAD"), cancellable = true)
	private void sotatweaks$previewInstead(DataComponentType<?> type, TooltipProvider.Getter<?> getter, Item.TooltipContext context,
			TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag, CallbackInfo ci) {
		if (type == DataComponents.CONTAINER && ShulkerBoxes.preview((ItemStack) (Object) this).isPresent()) {
			ci.cancel();
		}
	}
}
