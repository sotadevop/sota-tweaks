package io.github.sotadevop.sotatweaks.client.equipment;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import io.github.sotadevop.sotatweaks.equipment.GearVisibility;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Appearance settings on the client: sends which gear slots are hidden to the server (on joining a
 * world and after every change), and answers which armor pieces to leave out of the own view.
 */
public final class AppearanceClient {
	private AppearanceClient() {
	}

	public static void register() {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> send());
	}

	/** The hidden gear slots from the settings, as GearVisibility bits. */
	public static int hiddenMask() {
		SotaTweaksConfig.Appearance config = SotaTweaksConfig.get().appearance;
		int mask = 0;
		mask |= config.headgear ? 0 : GearVisibility.bit(ExtraSlot.HEADGEAR);
		mask |= config.elytra ? 0 : GearVisibility.bit(ExtraSlot.ELYTRA);
		mask |= config.backpack ? 0 : GearVisibility.bit(ExtraSlot.BACKPACK);
		mask |= config.totem ? 0 : GearVisibility.bit(ExtraSlot.TOTEM);
		mask |= config.light ? 0 : GearVisibility.bit(ExtraSlot.LIGHT);
		return mask;
	}

	/** Sends the hidden gear to the server, if connected to one that has the mod. */
	public static void send() {
		if (ClientPlayNetworking.canSend(GearVisibility.SetHiddenPayload.TYPE)) {
			ClientPlayNetworking.send(new GearVisibility.SetHiddenPayload(hiddenMask()));
		}
	}

	/** Whether the local player chose not to see this armor piece on themselves. */
	public static boolean armorHidden(EquipmentSlot slot) {
		SotaTweaksConfig.Appearance config = SotaTweaksConfig.get().appearance;
		return switch (slot) {
			case HEAD -> !config.helmet;
			case CHEST -> !config.chestplate;
			case LEGS -> !config.leggings;
			case FEET -> !config.boots;
			default -> false;
		};
	}
}
