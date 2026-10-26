package io.github.sotadevop.sotatweaks.pearl;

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
 * Registers the Permanent Ender Pearl. Like the Magic Mirror, the item stays registered while the
 * tweak is switched off, so pearls already in a world are never deleted.
 * The recipe lives in data/sotatweaks/recipe/permanent_ender_pearl.json.
 */
public final class PermanentPearl {
	public static final ResourceKey<Item> KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SotaTweaks.MOD_ID, "permanent_ender_pearl"));

	/** Same 1 second cooldown as a normal ender pearl (vanilla's use_cooldown component). */
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY,
			new PermanentPearlItem(new Item.Properties()
					.setId(KEY)
					.stacksTo(1)
					.useCooldown(1.0f)
					.rarity(Rarity.UNCOMMON)));

	private PermanentPearl() {
	}

	/** Called once at start-up; touching the class runs the registration above. */
	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.accept(ITEM));
	}
}
