package io.github.sotadevop.sotatweaks.client.warding;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.client.gui.TileScreen;
import io.github.sotadevop.sotatweaks.warding.WardingStone;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The list of blocks a Warding Stone can look like: every full, solid block (modded ones too),
 * sorted by name, with search, as tiles or rows like the Dimension Globe. "Own look" removes the
 * camouflage.
 */
public class CamouflageScreen extends TileScreen<Block> {
	private static final int SELECTED = 0xFF3A7F2A;
	private static final int NORMAL = 0xFF6B6B6B;
	private static List<Block> blocks;

	private final WardingScreen parent;

	public CamouflageScreen(WardingScreen parent) {
		super(Component.translatable("sotatweaks.warding.camouflage"));
		this.parent = parent;
	}

	/** Built once per game: the block list doesn't change while playing. */
	private static List<Block> blocks() {
		if (blocks == null) {
			blocks = BuiltInRegistries.BLOCK.keySet().stream()
					.filter(WardingStone::validCamouflage)
					.map(id -> BuiltInRegistries.BLOCK.getValue(id))
					.sorted(Comparator.comparing(block -> block.getName().getString().toLowerCase(Locale.ROOT)))
					.toList();
		}
		return blocks;
	}

	private boolean selected(Block block) {
		return this.parent.settings().camouflage().map(id -> id.equals(BuiltInRegistries.BLOCK.getKey(block))).orElse(false);
	}

	@Override
	protected List<Block> entries() {
		return blocks();
	}

	@Override
	protected boolean matches(Block entry, String query) {
		return super.matches(entry, query) || BuiltInRegistries.BLOCK.getKey(entry).toString().contains(query);
	}

	@Override
	protected void addControls(int headerY, int footerY) {
		this.addRenderableWidget(Button.builder(Component.translatable("sotatweaks.warding.own_look"), b -> this.choose(Optional.empty()))
				.bounds(this.left + this.panelWidth - 7 - footerButtonWidth(), footerY, footerButtonWidth(), 18)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.warding.own_look.description")))
				.build());
	}

	@Override
	protected int footerButtonWidth() {
		return 80;
	}

	@Override
	protected void drawIcon(GuiGraphicsExtractor graphics, Block entry, int x, int y, int size) {
		graphics.item(new ItemStack(entry), x + (size - 16) / 2, y + (size - 16) / 2);
	}

	@Override
	protected Component name(Block entry) {
		return entry.getName();
	}

	@Override
	protected Component subtitle(Block entry) {
		if (selected(entry)) {
			return Component.translatable("sotatweaks.warding.current");
		}
		Identifier id = BuiltInRegistries.BLOCK.getKey(entry);
		return Component.literal(id.getNamespace().equals("minecraft") ? "" : id.getNamespace());
	}

	@Override
	protected int color(Block entry) {
		return selected(entry) ? SELECTED : NORMAL;
	}

	@Override
	protected Component clickHint(Block entry) {
		return Component.translatable("sotatweaks.warding.use");
	}

	@Override
	protected void open(Block entry) {
		this.choose(Optional.of(BuiltInRegistries.BLOCK.getKey(entry)));
	}

	private void choose(Optional<Identifier> camouflage) {
		this.parent.setCamouflage(camouflage);
		this.minecraft.setScreenAndShow(this.parent);
	}

	@Override
	protected Component emptyText() {
		return Component.translatable("sotatweaks.warding.none_found");
	}

	@Override
	protected boolean grid() {
		return SotaTweaksConfig.get().wardingStone.grid;
	}

	@Override
	protected void setGrid(boolean grid) {
		SotaTweaksConfig.get().wardingStone.grid = grid;
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
