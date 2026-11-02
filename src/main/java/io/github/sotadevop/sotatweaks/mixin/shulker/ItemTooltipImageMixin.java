package io.github.sotadevop.sotatweaks.mixin.shulker;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.shulker.ShulkerBoxes;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Shulker preview: a filled box's tooltip carries its contents, drawn as slots by the client. */
@Mixin(Item.class)
public abstract class ItemTooltipImageMixin {
	@ModifyReturnValue(method = "getTooltipImage", at = @At("RETURN"))
	private Optional<TooltipComponent> sotatweaks$shulkerPreview(Optional<TooltipComponent> image, ItemStack stack) {
		return image.isPresent() ? image : ShulkerBoxes.preview(stack).map(TooltipComponent.class::cast);
	}
}
