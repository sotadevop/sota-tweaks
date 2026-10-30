package io.github.sotadevop.sotatweaks.client.travel;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.gui.TileScreen;
import io.github.sotadevop.sotatweaks.travel.DimensionGlobe;
import io.github.sotadevop.sotatweaks.travel.Waypoint;
import io.github.sotadevop.sotatweaks.travel.WaypointPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** The Dimension Globe's screen: a tab per dimension plus Favorites; waypoints as rows or tiles. */
public class GlobeScreen extends TileScreen<Waypoint> {
	private static final List<ResourceKey<Level>> FIRST = List.of(Level.OVERWORLD, Level.NETHER, Level.END);
	/** Selected tab: a dimension, or null for Favorites. Kept while the game runs. */
	private static ResourceKey<Level> tab;
	private static boolean tabChosen;

	public GlobeScreen() {
		super(Component.translatable("sotatweaks.globe.title"));
		if (!tabChosen) {
			tab = null;
		}
	}

	public static void open() {
		net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
		if (!tabChosen && minecraft.level != null) {
			tab = minecraft.level.dimension();
			tabChosen = true;
		}
		minecraft.setScreenAndShow(new GlobeScreen());
	}

	private List<ResourceKey<Level>> dimensions() {
		List<ResourceKey<Level>> list = new ArrayList<>(FIRST);
		Set<ResourceKey<Level>> known = this.minecraft.getConnection() == null ? Set.of() : this.minecraft.getConnection().levels();
		known.stream().filter(key -> !list.contains(key)).sorted(Comparator.comparing(key -> key.identifier().toString())).forEach(list::add);
		return list;
	}

	public static Component dimensionName(ResourceKey<Level> key) {
		Identifier id = key.identifier();
		String path = id.getPath();
		String nice = path.equals("overworld") ? "Overworld" : path.equals("the_nether") ? "Nether" : path.equals("the_end") ? "End"
				: Character.toUpperCase(path.charAt(0)) + path.substring(1).replace('_', ' ');
		return Component.literal(nice);
	}

	@Override
	protected void addControls(int headerY, int footerY) {
		int x = this.left + this.font.width(this.title) + 16;
		List<ResourceKey<Level>> tabs = new ArrayList<>();
		tabs.add(null);
		tabs.addAll(dimensions());
		int maxX = this.left + this.panelWidth - 30;
		for (ResourceKey<Level> key : tabs) {
			Component label = key == null ? Component.literal("★") : dimensionName(key);
			int w = this.font.width(label) + 8;
			if (x + w > maxX) {
				break;
			}
			Button button = Button.builder(label, b -> {
						tab = key;
						tabChosen = true;
						this.rebuildWidgets();
					})
					.bounds(x, headerY, w, 16)
					.tooltip(key == null ? net.minecraft.client.gui.components.Tooltip.create(Component.translatable("sotatweaks.globe.favorites")) : null)
					.build();
			button.active = !java.util.Objects.equals(tab, key);
			this.addRenderableWidget(button);
			x += w + 2;
		}
		this.addRenderableWidget(Button.builder(Component.translatable("sotatweaks.globe.add"),
						b -> this.minecraft.setScreenAndShow(new WaypointEditScreen(this, null)))
				.bounds(this.left + this.panelWidth - 7 - footerButtonWidth(), footerY, footerButtonWidth(), 18).build());
	}

	@Override
	protected int footerButtonWidth() {
		return 120;
	}

	/** The search looks through all waypoints, in every dimension. */
	@Override
	protected List<Waypoint> searchPool() {
		return DimensionGlobe.waypoints(this.minecraft.player);
	}

	@Override
	protected List<Waypoint> entries() {
		return DimensionGlobe.waypoints(this.minecraft.player).stream()
				.filter(w -> tab == null ? w.favorite() : w.dimension().equals(tab)).toList();
	}

	@Override
	protected void drawIcon(GuiGraphicsExtractor graphics, Waypoint entry, int x, int y, int size) {
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(entry.icon()));
		if (size >= 24) {
			var pose = graphics.pose();
			pose.pushMatrix();
			pose.translate(x + size / 2f - 12, y + size / 2f - 12);
			pose.scale(1.5f, 1.5f);
			graphics.item(stack, 0, 0);
			pose.popMatrix();
		} else {
			graphics.item(stack, x + (size - 16) / 2, y + (size - 16) / 2);
		}
	}

	@Override
	protected Component name(Waypoint entry) {
		return Component.literal(entry.name());
	}

	@Override
	protected Component subtitle(Waypoint entry) {
		if (this.minecraft.player != null && entry.dimension().equals(this.minecraft.player.level().dimension())) {
			int meters = (int) Math.sqrt(this.minecraft.player.blockPosition().distSqr(entry.pos()));
			return Component.translatable("sotatweaks.globe.distance", String.format("%,d", meters));
		}
		return dimensionName(entry.dimension());
	}

	@Override
	protected int color(Waypoint entry) {
		return 0xFF000000 | DyeColor.byId(entry.color()).getTextureDiffuseColor();
	}

	@Override
	protected Component clickHint(Waypoint entry) {
		return Component.translatable("sotatweaks.globe.travel");
	}

	@Override
	protected void open(Waypoint entry) {
		ClientPlayNetworking.send(WaypointPayload.simple(WaypointPayload.Action.TRAVEL, entry.id()));
		this.onClose();
	}

	@Override
	protected List<Action> actions(Waypoint entry) {
		boolean favorites = tab == null;
		List<Waypoint> list = entries();
		int index = searching() ? -1 : list.indexOf(entry);
		return List.of(
				new Action(grid() ? "◀" : "▲", Component.translatable("sotatweaks.globe.up"), index > 0,
						() -> ClientPlayNetworking.send(WaypointPayload.move(entry.id(), -1, favorites))),
				new Action(grid() ? "▶" : "▼", Component.translatable("sotatweaks.globe.down"), index >= 0 && index < list.size() - 1,
						() -> ClientPlayNetworking.send(WaypointPayload.move(entry.id(), 1, favorites))),
				new Action(entry.favorite() ? "★" : "☆", Component.translatable("sotatweaks.globe.favorite"), true,
						() -> ClientPlayNetworking.send(WaypointPayload.simple(WaypointPayload.Action.FAVORITE, entry.id()))),
				new Action("✎", Component.translatable("sotatweaks.globe.edit"), true,
						() -> this.minecraft.setScreenAndShow(new WaypointEditScreen(this, entry))),
				new Action("✕", Component.translatable("sotatweaks.globe.delete"), true, () -> this.minecraft.setScreenAndShow(
						new ConfirmScreen(yes -> {
							if (yes) {
								ClientPlayNetworking.send(WaypointPayload.simple(WaypointPayload.Action.DELETE, entry.id()));
							}
							this.minecraft.setScreenAndShow(this);
						}, Component.translatable("sotatweaks.globe.delete.title", entry.name()),
								Component.translatable("sotatweaks.globe.delete.text")))));
	}

	@Override
	protected Component emptyText() {
		return Component.translatable("sotatweaks.globe.empty");
	}

	@Override
	protected boolean grid() {
		return SotaTweaksConfig.get().dimensionGlobe.grid;
	}

	@Override
	protected void setGrid(boolean grid) {
		SotaTweaksConfig.get().dimensionGlobe.grid = grid;
	}
}
