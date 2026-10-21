package io.github.sotadevop.sotatweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * All settings, stored as JSON in config/sotatweaks.json, one section per tweak.
 *
 * <p>The settings screen runs on the client thread, the rules are read on the server thread, so the
 * fields are volatile: a change in the screen is seen by the server on its next tick. On a dedicated
 * server, the server's own file applies. A missing or broken file falls back to the defaults.
 *
 * <p>On first start, the settings of the old separate mods (config/betamenu.json and
 * config/nodurability.json) are taken over once, so nothing resets after the merge.
 */
public final class SotaTweaksConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir();
	private static final Path FILE = DIR.resolve("sotatweaks.json");

	private static SotaTweaksConfig instance = new SotaTweaksConfig();

	public final BetaMenu betaMenu = new BetaMenu();
	public final NoDurability noDurability = new NoDurability();
	public final MagicMirror magicMirror = new MagicMirror();
	public final KeepInventory keepInventory = new KeepInventory();

	/** Beta 1.7.3 look for the title screen, pause menu, options and world selection (client only). */
	public static final class BetaMenu {
		public volatile boolean enabled = true;
		/** true: the original Beta 1.7.3 dirt. false: the dirt of the active resource packs. */
		public volatile boolean betaDirt = true;
	}

	/** Item wear and hunger. {@code enabled = false} restores vanilla for both. */
	public static final class NoDurability {
		public volatile boolean enabled = true;
		/** true: items don't lose durability. */
		public volatile boolean noWear = true;
		/** Hunger speed in percent of vanilla: 100 = vanilla, 25 = four times slower, 0 = never hungry. */
		public volatile int hungerPercent = 100;

		public boolean blocksWear() {
			return enabled && noWear;
		}

		/** Multiplier for exhaustion, 0.0 to 1.0; 1.0 while the tweak is off. */
		public float hungerMultiplier() {
			return enabled ? Math.clamp(hungerPercent, 0, 100) / 100f : 1f;
		}
	}

	/** The Magic Mirror item. Off: the item stays, but right-clicking it does nothing. */
	public static final class MagicMirror {
		public volatile boolean enabled = true;
	}

	/** Keep items and experience on death, in every world, without changing the world's game rule. */
	public static final class KeepInventory {
		public volatile boolean enabled = true;
	}

	public static SotaTweaksConfig get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			migrateOldConfigs();
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			SotaTweaksConfig loaded = GSON.fromJson(reader, SotaTweaksConfig.class);
			if (loaded != null) {
				loaded.noDurability.hungerPercent = Math.clamp(loaded.noDurability.hungerPercent, 0, 100);
				instance = loaded;
			}
		} catch (IOException | JsonParseException e) {
			SotaTweaks.LOGGER.warn("Could not read {}, using defaults", FILE, e);
		}
	}

	public static void save() {
		try {
			Files.createDirectories(DIR);
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			SotaTweaks.LOGGER.warn("Could not save {}", FILE, e);
		}
	}

	/** Takes over the settings of the old Beta Menu and No Durability mods, if their files exist. */
	private static void migrateOldConfigs() {
		JsonObject beta = readJson(DIR.resolve("betamenu.json"));
		if (beta != null && beta.has("betaDirt")) {
			instance.betaMenu.betaDirt = beta.get("betaDirt").getAsBoolean();
		}
		JsonObject durability = readJson(DIR.resolve("nodurability.json"));
		if (durability != null) {
			if (durability.has("noWear")) {
				instance.noDurability.noWear = durability.get("noWear").getAsBoolean();
			}
			if (durability.has("hungerPercent")) {
				instance.noDurability.hungerPercent = Math.clamp(durability.get("hungerPercent").getAsInt(), 0, 100);
			}
		}
		if (beta != null || durability != null) {
			SotaTweaks.LOGGER.info("Took over settings from the old Beta Menu / No Durability config files");
		}
	}

	private static JsonObject readJson(Path file) {
		if (!Files.exists(file)) {
			return null;
		}
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			SotaTweaks.LOGGER.warn("Could not read old config {}, ignoring it", file, e);
			return null;
		}
	}
}
