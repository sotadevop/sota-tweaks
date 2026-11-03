package io.github.sotadevop.sotatweaks.client.whistle;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.gui.TileScreen;
import io.github.sotadevop.sotatweaks.companions.Companions;
import io.github.sotadevop.sotatweaks.whistle.Pet;
import io.github.sotadevop.sotatweaks.whistle.WhistlePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Whistle's screen: your animals with a small picture of each one (drawn from its last seen
 * data, so it is the real animal: its variant, collar, armor), where it is, and resting companions
 * greyed out. Clicking one calls it.
 */
public class WhistleScreen extends TileScreen<Pet> {
	private static List<Pet> pets;
	private static final Map<UUID, LivingEntity> MODELS = new HashMap<>();

	public WhistleScreen() {
		super(Component.translatable("sotatweaks.whistle.title"));
	}

	public static void open() {
		pets = null;
		MODELS.clear();
		ClientPlayNetworking.send(new WhistlePayloads.RequestPets());
		Minecraft.getInstance().setScreenAndShow(new WhistleScreen());
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(WhistlePayloads.PetList.TYPE, (payload, context) -> pets = payload.pets());
	}

	/** Whether the ★ tab (only starred animals) is open; remembered while the game runs. */
	private static boolean favoritesTab;

	private static boolean favorite(Pet pet) {
		return SotaTweaksConfig.get().whistle.favorites.contains(pet.id().toString());
	}

	private static String typeName(Pet pet) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(pet.type()).getDescription().getString().toLowerCase(java.util.Locale.ROOT);
	}

	/**
	 * The list order: starred animals first, resting companions last, and in between the chosen
	 * sort: nearest first (other dimensions after), by kind of animal, or by name.
	 */
	private Comparator<Pet> order() {
		Comparator<Pet> byName = Comparator.comparing(pet -> label(pet).getString().toLowerCase(java.util.Locale.ROOT));
		Comparator<Pet> sort = switch (SotaTweaksConfig.get().whistle.sort) {
			case DISTANCE -> Comparator.<Pet>comparingDouble(this::distance).thenComparing(byName);
			case ANIMAL -> Comparator.comparing(WhistleScreen::typeName).thenComparing(byName);
			case NAME -> byName;
		};
		return Comparator.<Pet>comparingInt(pet -> favorite(pet) ? 0 : 1)
				.thenComparingInt(pet -> pet.respawnSeconds() >= 0 ? 1 : 0)
				.thenComparing(sort);
	}

	/** Distance in blocks, or a huge number for another dimension. */
	private double distance(Pet pet) {
		if (this.minecraft.player == null || !pet.dimension().equals(this.minecraft.player.level().dimension())) {
			return Double.MAX_VALUE;
		}
		return Math.sqrt(this.minecraft.player.blockPosition().distSqr(pet.pos()));
	}

	/** Tabs (all / ★) after the title, and the sort button left of the view switch. */
	@Override
	protected void addControls(int headerY, int footerY) {
		int x = this.left + this.font.width(this.title) + 16;
		for (boolean starred : new boolean[] {false, true}) {
			Component label = starred ? Component.literal("★") : Component.translatable("sotatweaks.whistle.all");
			int w = this.font.width(label) + 10;
			Button tab = Button.builder(label, b -> {
						favoritesTab = starred;
						this.rebuildWidgets();
					})
					.bounds(x, headerY, w, 16)
					.tooltip(Tooltip.create(Component.translatable(starred ? "sotatweaks.whistle.favorites" : "sotatweaks.whistle.all.description")))
					.build();
			tab.active = favoritesTab != starred;
			this.addRenderableWidget(tab);
			x += w + 2;
		}
		SotaTweaksConfig.WhistleConfig config = SotaTweaksConfig.get().whistle;
		int sortWidth = 96;
		this.addRenderableWidget(CycleButton.<SotaTweaksConfig.WhistleConfig.Sort>builder(
						sort -> Component.translatable("sotatweaks.whistle.sort." + sort.name().toLowerCase(java.util.Locale.ROOT)), config.sort)
				.withValues(SotaTweaksConfig.WhistleConfig.Sort.values())
				.create(this.left + this.panelWidth - 7 - 20 - 4 - sortWidth, headerY, sortWidth, 16,
						Component.translatable("sotatweaks.whistle.sort"), (b, value) -> {
							config.sort = value;
							SotaTweaksConfig.save();
						}));
	}

	/** The list as last received (for tests). */
	public static List<Pet> pets() {
		return pets;
	}

	static Component label(Pet pet) {
		return pet.name().isEmpty() ? BuiltInRegistries.ENTITY_TYPE.getValue(pet.type()).getDescription() : Component.literal(pet.name());
	}

	private LivingEntity model(Pet pet) {
		return MODELS.computeIfAbsent(pet.id(), id -> {
			if (this.minecraft.level == null || pet.snapshot().isEmpty()) {
				return null;
			}
			try {
				Entity entity = EntityType.loadEntityRecursive(
						TagValueInput.create(ProblemReporter.DISCARDING, this.minecraft.level.registryAccess(), pet.snapshot()),
						this.minecraft.level, EntitySpawnReason.LOAD, loaded -> loaded);
				if (entity instanceof LivingEntity living) {
					living.setId(-1000 - MODELS.size()); // Only drawn, never added to the world; renderers need an ID.
					return living;
				}
				return null;
			} catch (RuntimeException e) {
				return null;
			}
		});
	}

	@Override
	protected List<Pet> entries() {
		if (pets == null) {
			return List.of();
		}
		return pets.stream().filter(pet -> !favoritesTab || favorite(pet)).sorted(this.order()).toList();
	}

	@Override
	protected void drawIcon(GuiGraphicsExtractor graphics, Pet entry, int x, int y, int size) {
		LivingEntity entity = model(entry);
		if (entity == null) {
			graphics.item(new ItemStack(Items.NAME_TAG), x + (size - 16) / 2, y + (size - 16) / 2);
			return;
		}
		float tall = Math.max(entity.getBbHeight(), entity.getBbWidth());
		boolean face = size >= 24;
		int scale = (int) ((face ? size * 1.6f : size * 0.9f) / tall);
		float yOffset = face ? 0.30f : 0.0625f;
		float lookX = x + size / 2f;
		float lookY = y + size / 2f - (face ? 0 : 4);
		InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x, y, x + size, y + size, Math.max(1, scale), yOffset, lookX, lookY, entity);
	}

	@Override
	protected Component name(Pet entry) {
		return label(entry);
	}

	@Override
	protected Component subtitle(Pet entry) {
		if (entry.respawnSeconds() >= 0) {
			return Component.translatable("sotatweaks.whistle.back_in", Companions.formatDelay(entry.respawnSeconds()));
		}
		if (this.minecraft.player != null && entry.dimension().equals(this.minecraft.player.level().dimension())) {
			int meters = (int) Math.sqrt(this.minecraft.player.blockPosition().distSqr(entry.pos()));
			return Component.translatable("sotatweaks.globe.distance", String.format("%,d", meters));
		}
		return io.github.sotadevop.sotatweaks.client.travel.GlobeScreen.dimensionName(entry.dimension());
	}

	@Override
	protected int color(Pet entry) {
		return 0xFF8B6B3E;
	}

	@Override
	protected boolean disabled(Pet entry) {
		return entry.respawnSeconds() >= 0;
	}

	/** Search by name or by kind of animal ("wolf"). */
	@Override
	protected boolean matches(Pet entry, String query) {
		return label(entry).getString().toLowerCase(java.util.Locale.ROOT).contains(query)
				|| BuiltInRegistries.ENTITY_TYPE.getValue(entry.type()).getDescription().getString().toLowerCase(java.util.Locale.ROOT).contains(query);
	}

	@Override
	protected List<Action> actions(Pet entry) {
		boolean hasHome = entry.home().isPresent();
		boolean starred = favorite(entry);
		return List.of(
				new Action(starred ? "★" : "☆", Component.translatable(starred ? "sotatweaks.whistle.unstar" : "sotatweaks.whistle.star"), true,
						() -> {
							java.util.Set<String> favorites = SotaTweaksConfig.get().whistle.favorites;
							if (!favorites.remove(entry.id().toString())) {
								favorites.add(entry.id().toString());
							}
							SotaTweaksConfig.save();
						}),
				new Action("\u2691", Component.translatable("sotatweaks.whistle.set_home"), true,
						() -> ClientPlayNetworking.send(new WhistlePayloads.Home(entry.id(), false))),
				new Action("\u2302", Component.translatable(hasHome ? "sotatweaks.whistle.send_home" : "sotatweaks.whistle.no_home"),
						hasHome && !disabled(entry), () -> {
							ClientPlayNetworking.send(new WhistlePayloads.Home(entry.id(), true));
							this.onClose();
						}));
	}

	@Override
	protected Component clickHint(Pet entry) {
		return Component.translatable("sotatweaks.whistle.call");
	}

	@Override
	protected void open(Pet entry) {
		ClientPlayNetworking.send(new WhistlePayloads.Summon(entry.id()));
		this.onClose();
	}

	@Override
	protected Component emptyText() {
		return Component.translatable(pets == null ? "sotatweaks.whistle.loading"
				: favoritesTab ? "sotatweaks.whistle.no_favorites" : "sotatweaks.whistle.empty");
	}

	@Override
	protected boolean grid() {
		return SotaTweaksConfig.get().whistle.grid;
	}

	@Override
	protected void setGrid(boolean grid) {
		SotaTweaksConfig.get().whistle.grid = grid;
	}
}
