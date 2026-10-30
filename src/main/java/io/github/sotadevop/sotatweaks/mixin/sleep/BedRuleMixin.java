package io.github.sotadevop.sotatweaks.mixin.sleep;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Sleep anytime: where beds normally only work in the dark (the Overworld), they work all day. */
@Mixin(BedRule.class)
public abstract class BedRuleMixin {
	@Shadow @Final private BedRule.Rule canSleep;

	@ModifyReturnValue(method = "canSleep(Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"))
	private boolean sotatweaks$anytime(boolean can, Level level) {
		return can || (this.canSleep == BedRule.Rule.WHEN_DARK && SotaTweaksConfig.get().sleep.enabled);
	}
}
