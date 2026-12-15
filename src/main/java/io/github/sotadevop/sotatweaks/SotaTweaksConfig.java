package io.github.sotadevop.sotatweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
 * <p>Older files are upgraded when loaded: the settings of the old separate mods
 * (config/betamenu.json, config/nodurability.json) and the 1.0 layout, where the hunger slider was
 * part of No Durability.
 */
public final class SotaTweaksConfig {
	/**
	 * Layout version of the file; 2: Hunger became its own tweak; 3: Elytra Slot became Equipment
	 * Slots; 4: Chest Search remembers the text by default.
	 */
	private static final int CURRENT_VERSION = 4;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir();
	private static final Path FILE = DIR.resolve("sotatweaks.json");

	private static SotaTweaksConfig instance = new SotaTweaksConfig();

	public int configVersion = CURRENT_VERSION;
	public final BetaMenu betaMenu = new BetaMenu();
	public final NoDurability noDurability = new NoDurability();
	public final Hunger hunger = new Hunger();
	public final EquipmentSlots equipmentSlots = new EquipmentSlots();
	public final MagicMirror magicMirror = new MagicMirror();
	public final KeepInventory keepInventory = new KeepInventory();
	public final PermanentPearl permanentPearl = new PermanentPearl();
	public final PermaRocketConfig permaRocket = new PermaRocketConfig();
	public final Magnet magnet = new Magnet();

	/** Item magnet: items and experience orbs nearby fly to the player. */
	public static final class Magnet {
		/** The strength steps: range in blocks. */
		public static final int[] RANGES = {3, 5, 8, 12, 16};
		public volatile boolean enabled = true;
		/** Index into {@link #RANGES}. */
		public volatile int strength = 2;
		/** Also pull items the player dropped (they come back once they can be picked up). */
		public volatile boolean pullOwnDrops = false;

		public int range() {
			return RANGES[Math.clamp(this.strength, 0, RANGES.length - 1)];
		}
	}
	public final TorchKey torchKey = new TorchKey();
	public final GameModeKeyConfig gameModeKey = new GameModeKeyConfig();
	public final Companions companions = new Companions();
	public final Backpack backpack = new Backpack();
	public final Appearance appearance = new Appearance();
	public final Enchanting enchanting = new Enchanting();
	public final DimensionGlobeConfig dimensionGlobe = new DimensionGlobeConfig();
	public final WhistleConfig whistle = new WhistleConfig();
	public final SleepConfig sleep = new SleepConfig();
	public final ChestSearch chestSearch = new ChestSearch();
	public final Replant replant = new Replant();
	public final MapWallConfig mapWall = new MapWallConfig();
	public final WorldSelectConfig worldSelect = new WorldSelectConfig();
	public final WardingStoneConfig wardingStone = new WardingStoneConfig();

	/** Warding Stone: stops hostile spawns around it; how a camouflaged stone can be recognised. */
	public static final class WardingStoneConfig {
		/** What gives a camouflaged stone away: a small engraved mark, a rare rune particle, or both. */
		public enum Recognition {
			MARK, PARTICLES, BOTH
		}

		public volatile boolean enabled = true;
		public volatile Recognition recognition = Recognition.BOTH;
		/** The camouflage list shows tiles (true) or rows. */
		public volatile boolean grid = true;

		public boolean showMark() {
			return this.recognition != Recognition.PARTICLES;
		}

		public boolean showParticles() {
			return this.recognition != Recognition.MARK;
		}
	}

	/** World selection: select several worlds (Select button, Ctrl-click, Shift-click) and delete them at once. */
	public static final class WorldSelectConfig {
		public volatile boolean enabled = true;
	}

	/** Map wall: fill a rectangle of item frames with maps of a chosen area. */
	public static final class MapWallConfig {
		public volatile boolean enabled = true;
	}
	public final Villagers villagers = new Villagers();
	public final AnvilConfig anvil = new AnvilConfig();
	public final LinkedConfig linked = new LinkedConfig();

	/** Linked Doors & Gates: neighbouring doors, fence gates and trapdoors open together. */
	public static final class LinkedConfig {
		public volatile boolean enabled = true;
		public volatile boolean doors = true;
		public volatile boolean gates = true;
		public volatile boolean trapdoors = true;
		/** Hide the posts between closed linked gates so a row looks like one long gate (client only). */
		public volatile boolean seamless = true;
	}

	/** Saplings lying on the ground plant themselves after a while. */
	public static final class Replant {
		public static final int MAX_DELAY_SECONDS = 60;
		public volatile boolean enabled = true;
		/** Seconds a sapling has to lie on the ground first (1 to 60). */
		public volatile int delay = 5;

		public int delayTicks() {
			return Math.clamp(this.delay, 1, MAX_DELAY_SECONDS) * 20;
		}
	}

	/** How fast villagers refill their trades. */
	public static final class Villagers {
		public volatile Restock restock = Restock.FAST;

		public enum Restock {
			/** Up to twice a day, at their job site. */
			VANILLA,
			/** Every 30 seconds at their job site, as often as needed. */
			FAST,
			/** Trades never run out. */
			INSTANT
		}
	}

	/** Anvil: no "Too Expensive!", the cost stops at 39 levels. */
	public static final class AnvilConfig {
		public static final int MAX_COST = 39;
		public volatile boolean enabled = true;
	}

	/** Beta 1.7.3 look for the title screen, pause menu, options and world selection (client only). */
	public static final class BetaMenu {
		public volatile boolean enabled = true;
		/** true: the original Beta 1.7.3 dirt, if a resource pack supplies it. false: the dirt of the active resource packs. */
		public volatile boolean betaDirt = true;
	}

	/** Items don't lose durability. */
	public static final class NoDurability {
		public volatile boolean enabled = true;
	}

	/** Slower hunger. {@code enabled = false} restores vanilla hunger whatever the slider says. */
	public static final class Hunger {
		public volatile boolean enabled = true;
		/** Hunger speed in percent of vanilla: 100 = vanilla, 25 = four times slower, 0 = never hungry. */
		public volatile int percent = 100;

		/** Multiplier for exhaustion, 0.0 to 1.0; 1.0 while the tweak is off. */
		public float multiplier() {
			return enabled ? Math.clamp(percent, 0, 100) / 100f : 1f;
		}
	}

	/**
	 * Extra slots for things worn only for their effect, so the armor slots stay free for armor:
	 * headgear (turtle shell, carved pumpkin, mob heads), elytra, totem and light (one torch or lantern).
	 */
	public static final class EquipmentSlots {
		/** Main switch for all the slots. */
		public volatile boolean enabled = true;
		public volatile boolean headgear = true;
		public volatile boolean elytra = true;
		public volatile boolean totem = true;
		public volatile boolean light = true;
		/** Blocks of free air the player needs below him for the elytra to open (0 = vanilla, no minimum). */
		public volatile int elytraMinHeight = 3;
		public static final int MAX_ELYTRA_MIN_HEIGHT = 10;
		/** Where the slots sit in the survival inventory (client only). */
		public volatile Position position = Position.AUTO;

		public enum Position {
			/** Above the offhand if the inventory texture has room there, else above the armor. */
			AUTO,
			/** A column above the offhand slot, inside the inventory window. Native look with vanilla textures. */
			NEXT_TO_OFFHAND,
			/** A row above the armor column, just outside the window. For resource packs that fill the other spot. */
			ABOVE_ARMOR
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

	/** Owned animals come back after being killed, unless their owner killed them with a direct hit. */
	public static final class Companions {
		public static final int MAX_DELAY_SECONDS = 30 * 60;
		public volatile boolean enabled = true;
		/** How long until a companion comes back, in seconds (0 to 30 minutes). */
		public volatile int delay = 5 * 60;

		public int delaySeconds() {
			return Math.clamp(this.delay, 0, MAX_DELAY_SECONDS);
		}
	}

	/**
	 * What shows on the player's character model (client only). Gear switched off here is hidden
	 * for everyone (the choice is sent to the server); armor switched off is hidden only in this
	 * player's own view. Only the look changes.
	 */
	public static final class Appearance {
		public volatile boolean helmet = true;
		public volatile boolean chestplate = true;
		public volatile boolean leggings = true;
		public volatile boolean boots = true;
		public volatile boolean headgear = true;
		public volatile boolean elytra = true;
		public volatile boolean backpack = true;
		public volatile boolean light = true;
		public volatile boolean totem = true;
	}

	/**
	 * Chosen enchanting: the enchanting table lists every enchantment that fits the item and you pick
	 * one, instead of three random offers. Off: vanilla's table.
	 */
	/** The Dimension Globe (waypoints and travel). {@code grid}: the screen shows tiles instead of a list. */
	public static final class DimensionGlobeConfig {
		public volatile boolean enabled = true;
		public volatile boolean grid = false;
	}

	/** The Whistle (call your animals). {@code grid}: the screen shows tiles instead of a list. */
	public static final class WhistleConfig {
		public volatile boolean enabled = true;
		public volatile boolean grid = false;
		/** How the list is sorted (client only). */
		public volatile Sort sort = Sort.DISTANCE;
		/** The starred animals, by UUID (client only). */
		public java.util.Set<String> favorites = new java.util.LinkedHashSet<>();

		public enum Sort {
			/** Nearest first; animals in other dimensions after them. */
			DISTANCE,
			/** By kind of animal (all cats together, ...), then by name. */
			ANIMAL,
			/** Alphabetically by name. */
			NAME
		}
	}

	/** Sleep anytime: beds work all day, and you choose to wake up in the morning or at night. */
	public static final class SleepConfig {
		public volatile boolean enabled = true;
	}

	public static final class Enchanting {
		public volatile boolean enabled = true;
	}

	/** The backpack: worn in its own slot, adds 27 slots under the inventory (beside it only when the screen is too short). */
	public static final class Backpack {
		public volatile boolean enabled = true;
		/** When the inventory is full, picked-up items go into the worn backpack. */
		public volatile boolean autoPickup = true;
	}

	/** The Perma Rocket item. Off: the item stays, but using it does nothing. */
	public static final class PermaRocketConfig {
		public volatile boolean enabled = true;
	}

	/** The Permanent Ender Pearl item. Off: the item stays, but throwing it does nothing. */
	public static final class PermanentPearl {
		public volatile boolean enabled = true;
	}

	/**
	 * A key that places a torch from the inventory where you look, without switching items. Never
	 * takes the torch of the light slot. The key itself is set in Controls (unbound at first).
	 */
	public static final class GameModeKeyConfig {
		public volatile boolean enabled = true;
	}

	public static final class TorchKey {
		public volatile boolean enabled = true;
	}

	/** A search field in chests, barrels, shulker boxes and the ender chest that highlights matching items (client only). */
	public static final class ChestSearch {
		public volatile boolean enabled = true;
		/** Also match the names of an item's enchantments. */
		public volatile boolean matchEnchantments = true;
		/** Also match items stored inside shulker boxes and bundles. */
		public volatile boolean searchInside = true;
		/** Keep the search text when the next container is opened, until it is cleared or the game closes. */
		public volatile boolean remember = true;
	}

	public static SotaTweaksConfig get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			migrateOldMods();
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			boolean upgraded = upgrade(json);
			SotaTweaksConfig loaded = GSON.fromJson(json, SotaTweaksConfig.class);
			if (loaded != null) {
				loaded.hunger.percent = Math.clamp(loaded.hunger.percent, 0, 100);
				if (loaded.equipmentSlots.position == null) {
					// Gson sets unknown enum names to null, e.g. after a hand edit.
					loaded.equipmentSlots.position = EquipmentSlots.Position.AUTO;
				}
				if (loaded.whistle.sort == null) {
					loaded.whistle.sort = WhistleConfig.Sort.DISTANCE;
				}
				if (loaded.whistle.favorites == null) {
					loaded.whistle.favorites = new java.util.LinkedHashSet<>();
				}
				if (loaded.wardingStone.recognition == null) {
					loaded.wardingStone.recognition = WardingStoneConfig.Recognition.BOTH;
				}
				if (loaded.villagers.restock == null) {
					loaded.villagers.restock = Villagers.Restock.FAST;
				}
				loaded.configVersion = CURRENT_VERSION;
				instance = loaded;
			}
			if (upgraded) {
				save();
			}
		} catch (IOException | RuntimeException e) {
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

	/**
	 * Moves settings from older layouts to the current one so nothing resets. Returns true if
	 * anything changed.
	 * <ul>
	 * <li>Version 1 (SotaTweaks 1.0) kept the hunger slider and a separate wear toggle inside
	 * noDurability.</li>
	 * <li>Version 2 (1.1) had a single elytraSlot section.</li>
	 * </ul>
	 */
	private static boolean upgrade(JsonObject json) {
		int version = json.has("configVersion") ? json.get("configVersion").getAsInt() : 1;
		if (version >= CURRENT_VERSION) {
			return false;
		}
		JsonObject elytraSlot = object(json, "elytraSlot");
		if (elytraSlot != null) {
			JsonObject slots = new JsonObject();
			slots.addProperty("elytra", bool(elytraSlot, "enabled", true));
			if (elytraSlot.has("position")) {
				slots.add("position", elytraSlot.get("position"));
			}
			json.add("equipmentSlots", slots);
			json.remove("elytraSlot");
		}
		JsonObject noDurability = object(json, "noDurability");
		if (version < 2 && noDurability != null) {
			boolean enabled = bool(noDurability, "enabled", true);
			boolean noWear = bool(noDurability, "noWear", true);
			JsonObject hunger = new JsonObject();
			// In 1.0 the hunger slider only applied while No Durability was switched on.
			hunger.addProperty("enabled", enabled);
			hunger.addProperty("percent", noDurability.has("hungerPercent") ? noDurability.get("hungerPercent").getAsInt() : 100);
			json.add("hunger", hunger);
			noDurability.addProperty("enabled", enabled && noWear);
			noDurability.remove("noWear");
			noDurability.remove("hungerPercent");
		}
		JsonObject chestSearch = object(json, "chestSearch");
		if (version < 4 && chestSearch != null) {
			// The user asked for the search to stay between chests; files from 1.3/1.4 saved "off".
			chestSearch.addProperty("remember", true);
		}
		SotaTweaks.LOGGER.info("Upgraded {} from layout version {} to {}", FILE, version, CURRENT_VERSION);
		return true;
	}

	/** Takes over the settings of the old Beta Menu and No Durability mods, if their files exist. */
	private static void migrateOldMods() {
		JsonObject beta = readJson(DIR.resolve("betamenu.json"));
		if (beta != null) {
			instance.betaMenu.betaDirt = bool(beta, "betaDirt", true);
		}
		JsonObject durability = readJson(DIR.resolve("nodurability.json"));
		if (durability != null) {
			instance.noDurability.enabled = bool(durability, "noWear", true);
			if (durability.has("hungerPercent")) {
				instance.hunger.percent = Math.clamp(durability.get("hungerPercent").getAsInt(), 0, 100);
			}
		}
		if (beta != null || durability != null) {
			SotaTweaks.LOGGER.info("Took over settings from the old Beta Menu / No Durability config files");
		}
	}

	private static JsonObject object(JsonObject json, String key) {
		JsonElement element = json.get(key);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
	}

	private static boolean bool(JsonObject json, String key, boolean fallback) {
		return json.has(key) ? json.get(key).getAsBoolean() : fallback;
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
