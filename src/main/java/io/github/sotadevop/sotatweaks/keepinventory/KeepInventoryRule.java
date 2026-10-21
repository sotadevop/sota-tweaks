package io.github.sotadevop.sotatweaks.keepinventory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Shared by both keep-inventory mixins. Only the keep_inventory rule is changed; any other game rule
 * read at the same spot passes through untouched.
 *
 * <p>Lives outside the mixin package on purpose: Mixin refuses to load any class from that package
 * as a normal class.
 */
public final class KeepInventoryRule {
	private KeepInventoryRule() {
	}

	public static Object read(GameRules rules, GameRule<?> rule, Operation<Object> original) {
		if (rule == GameRules.KEEP_INVENTORY && SotaTweaksConfig.get().keepInventory.enabled) {
			return Boolean.TRUE;
		}
		return original.call(rules, rule);
	}
}
