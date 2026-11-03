package io.github.sotadevop.sotatweaks.rocket;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * Registers the Perma Rocket: an elytra boost that never runs out. Like the Perma Pearl, the item
 * stays registered while the tweak is off. Recipe: data/sotatweaks/recipe/perma_rocket.json.
 */
public final class PermaRocket {
	public static final ResourceKey<Item> KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "perma_rocket"));

	/** 1 second between uses (vanilla's use_cooldown component), so it can't be spammed. */
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY,
			new PermaRocketItem(new Item.Properties()
					.setId(KEY)
					.stacksTo(1)
					.useCooldown(1.0f)
					.rarity(Rarity.UNCOMMON)));

	private PermaRocket() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.accept(ITEM));
	}
}
