package io.github.sotadevop.sotatweaks.magicmirror;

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
 * Registers the Magic Mirror. The item is always registered, even when the tweak is switched off in
 * the settings: removing a registered item would delete every mirror already in a world.
 * The recipe lives in data/sotatweaks/recipe/magic_mirror.json.
 */
public final class MagicMirror {
	public static final ResourceKey<Item> KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "magic_mirror"));

	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY,
			new MagicMirrorItem(new Item.Properties()
					.setId(KEY)
					.stacksTo(1)
					.rarity(Rarity.UNCOMMON)));

	private MagicMirror() {
	}

	/** Called once at start-up; touching the class runs the registration above. */
	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.accept(ITEM));
	}
}
