package io.github.sotadevop.sotatweaks.mixin.keepinventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.keepinventory.KeepInventoryRule;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keep Inventory, part 2 of 2: on respawn the game builds a new player object and copies the items,
 * experience and score over only if keep_inventory is true (restoreFrom).
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@WrapOperation(
			method = "restoreFrom",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"
			)
	)
	private Object sotatweaks$keepInventoryOnRespawn(GameRules rules, GameRule<?> rule, Operation<Object> original) {
		return KeepInventoryRule.read(rules, rule, original);
	}
}
