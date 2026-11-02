package io.github.sotadevop.sotatweaks.mixin.world;

import io.github.sotadevop.sotatweaks.world.Replant;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Auto-replant: a sapling item that has lain on the ground long enough plants itself. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityReplantMixin {
	@Inject(method = "tick", at = @At("RETURN"))
	private void sotatweaks$replant(CallbackInfo ci) {
		Replant.tick((ItemEntity) (Object) this);
	}
}
