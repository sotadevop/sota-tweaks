package io.github.sotadevop.sotatweaks.mixin.keepinventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.keepinventory.KeepInventoryRule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keep Inventory, part 1 of 2: on death, the player drops no items (dropEquipment) and no
 * experience (getBaseExperienceReward). Both read the keep_inventory game rule; the tweak makes them
 * see "true" without changing the rule stored in the world.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@WrapOperation(
			method = {"dropEquipment", "getBaseExperienceReward"},
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"
			),
			require = 2
	)
	private Object sotatweaks$keepInventoryOnDeath(GameRules rules, GameRule<?> rule, Operation<Object> original) {
		return KeepInventoryRule.read(rules, rule, original);
	}
}
