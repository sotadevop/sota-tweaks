package io.github.sotadevop.sotatweaks.client.compat;

import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * Integrations that reach into another mod's internal code can stop working when that mod updates,
 * without any error. This checks them once at startup and writes one clear log line for each one
 * that no longer fits, so a silent loss shows up in the log.
 */
public final class CompatCheck {
	private static final Logger LOGGER = LogUtils.getLogger();

	private CompatCheck() {
	}

	public static void run() {
		// The two IPN mixins are optional (require = 0): if IPN renames these, they just don't apply.
		check("inventoryprofilesnext", "Inventory Profiles Next",
				"the backpack may be sorted like a chest and the profile bar may sit over the backpack rows",
				"org.anti_ad.mc.ipnext.inventory.AreaTypes#getPlayerStorage",
				"org.anti_ad.mc.ipnext.inventory.AreaTypes#getItemStorage",
				"org.anti_ad.mc.ipnext.inventory.AreaTypes#getSortableItemStorage",
				"org.anti_ad.mc.ipnext.gui.inject.ProfilesUICollectionWidget");
	}

	/** Each target is "class" or "class#method". */
	private static void check(String modId, String name, String effect, String... targets) {
		if (!FabricLoader.getInstance().isModLoaded(modId)) {
			return;
		}
		ClassLoader loader = CompatCheck.class.getClassLoader();
		for (String target : targets) {
			String[] parts = target.split("#");
			try {
				Class<?> type = Class.forName(parts[0], false, loader);
				if (parts.length > 1 && java.util.Arrays.stream(type.getDeclaredMethods()).noneMatch(m -> m.getName().equals(parts[1]))) {
					throw new NoSuchMethodException(target);
				}
			} catch (ReflectiveOperationException | LinkageError e) {
				LOGGER.warn("[Sota Tweaks] {} changed its code ({} is missing): {} until Sota Tweaks is updated",
						name, target, effect);
				return;
			}
		}
	}
}
