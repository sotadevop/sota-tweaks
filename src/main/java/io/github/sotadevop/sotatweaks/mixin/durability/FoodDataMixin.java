package io.github.sotadevop.sotatweaks.mixin.durability;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * No Durability: slows down hunger.
 *
 * <p>Everything that makes you hungry (walking, sprinting, jumping, mining, fighting, healing,
 * the Hunger effect) adds "exhaustion" through {@code FoodData.addExhaustion}; every 4 points of
 * exhaustion cost saturation, then a hunger point. Scaling the amount here scales all of them
 * evenly. At 0 the bar never goes down, and natural healing becomes free.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
	@ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
	private float sotatweaks$scaleHunger(float exhaustion) {
		return exhaustion * SotaTweaksConfig.get().noDurability.hungerMultiplier();
	}
}
