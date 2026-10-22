package io.github.sotadevop.sotatweaks.client.compat;

import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import dev.lambdaurora.lambdynlights.api.entity.EntityLightSourceManager;
import dev.lambdaurora.lambdynlights.api.entity.luminance.EntityLuminance;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager;
import dev.yumi.commons.event.Event;
import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * LambDynamicLights integration: players give off the light of the torch or lantern in their light
 * slot, exactly as if they held it (LambDynamicLights decides how bright each item is).
 *
 * <p>Loaded only by LambDynamicLights, through its "lambdynlights:initializer" entrypoint, so the
 * mod runs fine without it. LambDynamicLights lights a player with the brightest of the held items
 * and of the registered entity light sources; this registers one such source for players.
 */
public final class LambDynLightsCompat implements DynamicLightsInitializer {
	/** Set once LambDynamicLights has called in; for the client test. */
	public static volatile boolean initialized;

	@Override
	public void onInitializeDynamicLights(DynamicLightsContext context) {
		Event<Identifier, EntityLightSourceManager.OnRegister> event = context.entityLightSourceManager().onRegisterEvent();
		// Called again on every resource reload, when LambDynamicLights rebuilds its light sources.
		event.register(event.defaultPhaseId(), registry -> registry.register(EntityTypes.PLAYER, LightSlotLuminance.INSTANCE));
		initialized = true;
	}

	/** The light of the item in a player's light slot; 0 without one or while the slot is switched off. */
	public static final class LightSlotLuminance implements EntityLuminance {
		public static final LightSlotLuminance INSTANCE = new LightSlotLuminance();
		private static final Type TYPE = Type.registerSimple(
				Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "light_slot"), INSTANCE);

		private LightSlotLuminance() {
		}

		@Override
		public Type type() {
			return TYPE;
		}

		@Override
		public int getLuminance(ItemLightSourceManager items, Entity entity) {
			if (!(entity instanceof Player player)) {
				return 0;
			}
			ItemStack light = ExtraSlot.LIGHT.getIfEnabled(player);
			// Underwater, items like the torch go out (LambDynamicLights' own water rules).
			return light.isEmpty() ? 0 : items.getLuminance(light, player.isUnderWater());
		}
	}
}
