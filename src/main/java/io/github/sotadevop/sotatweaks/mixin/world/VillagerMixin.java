package io.github.sotadevop.sotatweaks.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig.Villagers.Restock;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Villager restock speed. Vanilla: at most twice a day, 2 minutes apart, at the job site.
 * Fast: every 30 seconds at the job site, no daily limit. Instant: a trade is refilled right after
 * it is used.
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
	@Unique private static final long FAST_INTERVAL = 30 * 20;

	@Shadow private long lastRestockGameTime;

	@ModifyReturnValue(method = "allowedToRestock", at = @At("RETURN"))
	private boolean sotatweaks$restockSpeed(boolean allowed) {
		if (SotaTweaksConfig.get().villagers.restock == Restock.VANILLA) {
			return allowed;
		}
		return ((Villager) (Object) this).level().getGameTime() > this.lastRestockGameTime + FAST_INTERVAL;
	}

	@Inject(method = "rewardTradeXp", at = @At("TAIL"))
	private void sotatweaks$instantRestock(MerchantOffer offer, CallbackInfo ci) {
		if (SotaTweaksConfig.get().villagers.restock == Restock.INSTANT) {
			offer.resetUses();
		}
	}
}
