package io.github.sotadevop.sotatweaks.client.mapwall;

import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.mapwall.MapWall;
import io.github.sotadevop.sotatweaks.mapwall.MapWallPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * The map wall screen, in the same window style as the Dimension Globe and the Whistle, made to
 * look like a table of vanilla maps: every square is a piece of map paper showing the real terrain
 * in map colors (where the game has the area loaded), you are the white map marker, and the cost
 * is an empty map with its count. Clicking a square moves the wall's area there. With 3D Maps
 * installed, its 2D/3D switch and start level are set here for the whole wall.
 */
public class MapWallScreen extends Screen {
	private static final int PAD = 7;
	private static final int HEADER = 24;
	private static final int FOOTER = 26;
	private static final int MAPS3D_ROW = 22;
	private static final int SAMPLES = 8;
	private static final int LABEL = 0xFF404040;
	private static final int DIM = 0xFF808080;
	private static final int PAPER = 0xFFD8C8A0;
	private static final int SELECTION = 0x5040A0FF;
	private static final int SELECTION_EDGE = 0xFF2060C0;
	private static final int OLD_AREA = 0xFFC0A020;
	private static final Identifier MAP_PAPER = Identifier.withDefaultNamespace("textures/map/map_background.png");
	private static final Identifier PLAYER_MARKER = Identifier.withDefaultNamespace("textures/map/decorations/player.png");

	private final MapWallPayloads.Open open;
	private int originX;
	private int originZ;
	private int scale;
	private boolean rendering3D;
	private int startY;
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private int cell;
	private int columns;
	private int rows;
	private int viewX;
	private int viewZ;
	/** Terrain colors per visible square, SAMPLES x SAMPLES each (0 = not loaded). */
	private int[][] terrain = new int[0][];

	public MapWallScreen(MapWallPayloads.Open open) {
		super(Component.translatable("sotatweaks.mapwall.title"));
		this.open = open;
		this.originX = open.originX();
		this.originZ = open.originZ();
		this.scale = open.scale();
		this.rendering3D = open.maps3d().rendering3D();
		this.startY = open.maps3d().startY();
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MapWallPayloads.Open.TYPE,
				(payload, context) -> Minecraft.getInstance().setScreenAndShow(new MapWallScreen(payload)));
	}

	private boolean maps3d() {
		return this.open.maps3d().installed();
	}

	private int gridX() {
		return this.left + PAD;
	}

	private int gridY() {
		return this.top + HEADER;
	}

	private int gridW() {
		return this.panelWidth - 2 * PAD;
	}

	private int gridH() {
		return this.panelHeight - HEADER - FOOTER - (maps3d() ? MAPS3D_ROW : 0);
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(320, this.width - 20);
		this.panelHeight = Math.min(240, this.height - 16);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;
		this.cell = Math.max(8, Math.min(gridW() / Math.max(this.open.width() + 4, 7), gridH() / Math.max(this.open.height() + 4, 5)));
		this.columns = gridW() / this.cell;
		this.rows = gridH() / this.cell;
		this.centerView();

		if (maps3d()) {
			int y = gridY() + this.rows * this.cell + 4;
			int half = (gridW() - 4) / 2;
			this.addRenderableWidget(CycleButton.booleanBuilder(Component.literal("3D"), Component.literal("2D"), this.rendering3D)
					.create(gridX(), y, half, 18, Component.translatable("sotatweaks.mapwall.view"), (b, v) -> {
						this.rendering3D = v;
						this.sendSettings();
					}))
					.setTooltip(Tooltip.create(Component.translatable("sotatweaks.mapwall.view.description")));
			StartYSlider slider = new StartYSlider(gridX() + half + 4, y, gridW() - half - 4, 18);
			slider.setTooltip(Tooltip.create(Component.translatable("sotatweaks.mapwall.starty.description")));
			this.addRenderableWidget(slider);
		}

		int footerY = this.top + this.panelHeight - FOOTER + 4;
		int x = this.left + PAD;
		this.addRenderableWidget(Button.builder(Component.literal("-"), b -> this.zoom(1))
				.bounds(x, footerY, 18, 18)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.mapwall.zoomout")))
				.build()).active = this.scale < MapWall.MAX_SCALE;
		this.addRenderableWidget(Button.builder(Component.literal("+"), b -> this.zoom(-1))
				.bounds(x + 20, footerY, 18, 18)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.mapwall.zoomin")))
				.build()).active = this.scale > 0;
		Button build = Button.builder(Component.translatable("sotatweaks.mapwall.build"), b -> {
					if (changesMaps()) {
						ClientPlayNetworking.send(new MapWallPayloads.Build(this.open.frame(), this.originX, this.originZ, this.scale,
								this.rendering3D, this.startY));
					}
					this.onClose();
				})
				.bounds(this.left + this.panelWidth - PAD - 90, footerY, 90, 18)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.mapwall.build.description")))
				.build();
		this.buildButton = this.addRenderableWidget(build);
		this.updateBuildButton();
		this.sampleTerrain();
	}

	/** 2D/3D and the start level apply to the whole wall right away; nothing else changes. */
	private void sendSettings() {
		ClientPlayNetworking.send(new MapWallPayloads.Settings(this.open.frame(), this.rendering3D, this.startY));
	}

	/** Whether the button would make or change maps (area, zoom or empty frames), or just close. */
	private boolean changesMaps() {
		return !this.open.existing() || this.open.cost() > 0 || this.originX != this.open.originX()
				|| this.originZ != this.open.originZ() || this.scale != this.open.scale();
	}

	private Button buildButton;

	private void updateBuildButton() {
		if (this.buildButton != null) {
			this.buildButton.setMessage(Component.translatable(changesMaps() ? "sotatweaks.mapwall.build" : "gui.done"));
			this.buildButton.active = !changesMaps() || enoughMaps();
		}
	}

	private boolean creative() {
		return this.minecraft.player != null && this.minecraft.player.isCreative();
	}

	private boolean enoughMaps() {
		return this.open.cost() == 0 || creative() || this.open.have() >= this.open.cost();
	}

	/** Zooming keeps the wall's middle where it is (as close as the other grid allows). */
	private void zoom(int delta) {
		int newScale = Math.clamp(this.scale + delta, 0, MapWall.MAX_SCALE);
		if (newScale == this.scale) {
			return;
		}
		int oldSize = 128 << this.scale;
		int newSize = 128 << newScale;
		double midX = (this.originX + this.open.width() / 2.0) * oldSize;
		double midZ = (this.originZ + this.open.height() / 2.0) * oldSize;
		this.scale = newScale;
		this.originX = (int) Math.floor(midX / newSize - this.open.width() / 2.0 + 0.5);
		this.originZ = (int) Math.floor(midZ / newSize - this.open.height() / 2.0 + 0.5);
		this.rebuildWidgets();
	}

	private void centerView() {
		this.viewX = this.originX + this.open.width() / 2 - this.columns / 2;
		this.viewZ = this.originZ + this.open.height() / 2 - this.rows / 2;
	}

	/**
	 * Reads the terrain for the visible squares from the chunks the game has loaded, like a map
	 * being drawn: the top block's map color. Done once per view, not every frame.
	 */
	private void sampleTerrain() {
		this.terrain = new int[this.columns * this.rows][];
		ClientLevel level = this.minecraft.level;
		if (level == null) {
			return;
		}
		int size = 128 << this.scale;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int c = 0; c < this.columns; c++) {
			for (int r = 0; r < this.rows; r++) {
				int[] colors = new int[SAMPLES * SAMPLES];
				int startX = (this.viewX + c) * size - 64;
				int startZ = (this.viewZ + r) * size - 64;
				boolean any = false;
				for (int i = 0; i < SAMPLES; i++) {
					for (int j = 0; j < SAMPLES; j++) {
						int x = startX + (int) ((i + 0.5) * size / SAMPLES);
						int z = startZ + (int) ((j + 0.5) * size / SAMPLES);
						LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
						if (chunk == null || chunk.isEmpty()) {
							continue;
						}
						int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
						BlockState state;
						MapColor color;
						do {
							state = chunk.getBlockState(pos.set(x, y, z));
							color = state.getMapColor(level, pos);
							y--;
						} while (color == MapColor.NONE && y > level.getMinY());
						colors[i + j * SAMPLES] = 0xFF000000 | color.col;
						any = true;
					}
				}
				this.terrain[c + r * this.columns] = any ? colors : null;
			}
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		Skin.get().window(graphics, this.left, this.top, this.panelWidth, this.panelHeight);
		Skin.get().inset(graphics, gridX() - 1, gridY() - 1, this.columns * this.cell + 2, this.rows * this.cell + 2);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(this.font, this.title, this.left + PAD + 1, this.top + PAD - 1, LABEL, false);
		Component size = Component.translatable("sotatweaks.mapwall.size", this.open.width(), this.open.height(),
				Component.translatable("sotatweaks.mapwall.zoom." + this.scale));
		graphics.text(this.font, size, this.left + this.panelWidth - PAD - this.font.width(size), this.top + PAD - 1, DIM, false);

		int gx = gridX();
		int gy = gridY();
		for (int c = 0; c < this.columns; c++) {
			for (int r = 0; r < this.rows; r++) {
				drawSquare(graphics, gx + c * this.cell, gy + r * this.cell, this.terrain.length > c + r * this.columns
						? this.terrain[c + r * this.columns] : null);
			}
		}
		if (this.open.existing() && this.scale == this.open.scale()) {
			box(graphics, this.open.originX(), this.open.originZ(), OLD_AREA, 0);
		}
		box(graphics, this.originX, this.originZ, SELECTION_EDGE, SELECTION);
		drawPlayer(graphics);

		// The cost: an empty map with how many are needed, red when you don't have enough.
		int footerY = this.top + this.panelHeight - FOOTER + 4;
		int itemX = this.left + PAD + 44;
		graphics.item(new ItemStack(Items.MAP), itemX, footerY + 1);
		Component cost = this.open.cost() == 0 || creative()
				? Component.translatable("sotatweaks.mapwall.free")
				: Component.translatable("sotatweaks.mapwall.cost", this.open.cost(), this.open.have());
		graphics.text(this.font, cost, itemX + 20, footerY + 5, enoughMaps() ? LABEL : 0xFFB02020, false);
		if (mouseX >= gx && mouseY >= gy && mouseX < gx + this.columns * this.cell && mouseY < gy + this.rows * this.cell) {
			graphics.setTooltipForNextFrame(this.font, Component.translatable("sotatweaks.mapwall.click"), mouseX, mouseY);
		}
	}

	/** One map: the vanilla map paper with the terrain on it, or blank paper where nothing is loaded. */
	private void drawSquare(GuiGraphicsExtractor graphics, int x, int y, int[] colors) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, MAP_PAPER, x, y, 0, 0, this.cell, this.cell, this.cell, this.cell);
		if (colors == null) {
			return;
		}
		int inner = this.cell - 2;
		for (int i = 0; i < SAMPLES; i++) {
			for (int j = 0; j < SAMPLES; j++) {
				int color = colors[i + j * SAMPLES];
				if (color == 0) {
					continue;
				}
				int x0 = x + 1 + i * inner / SAMPLES;
				int x1 = x + 1 + (i + 1) * inner / SAMPLES;
				int y0 = y + 1 + j * inner / SAMPLES;
				int y1 = y + 1 + (j + 1) * inner / SAMPLES;
				graphics.fill(x0, y0, x1, y1, color);
			}
		}
	}

	/** You: the white marker of a vanilla map, pointing where you look. */
	private void drawPlayer(GuiGraphicsExtractor graphics) {
		int size = 128 << this.scale;
		double px = (this.open.playerX() + 64) / (double) size - this.viewX;
		double pz = (this.open.playerZ() + 64) / (double) size - this.viewZ;
		if (px < 0 || pz < 0 || px >= this.columns || pz >= this.rows || this.minecraft.player == null) {
			return;
		}
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate((float) (gridX() + px * this.cell), (float) (gridY() + pz * this.cell));
		pose.rotate((float) Math.toRadians(this.minecraft.player.getYRot() + 180));
		graphics.blit(RenderPipelines.GUI_TEXTURED, PLAYER_MARKER, -4, -4, 0, 0, 8, 8, 8, 8);
		pose.popMatrix();
	}

	/** A box the size of the wall with its top-left map cell at (cx, cz). */
	private void box(GuiGraphicsExtractor graphics, int cx, int cz, int edge, int fill) {
		int x0 = Math.max(gridX(), gridX() + (cx - this.viewX) * this.cell);
		int y0 = Math.max(gridY(), gridY() + (cz - this.viewZ) * this.cell);
		int x1 = Math.min(gridX() + this.columns * this.cell, gridX() + (cx - this.viewX + this.open.width()) * this.cell);
		int y1 = Math.min(gridY() + this.rows * this.cell, gridY() + (cz - this.viewZ + this.open.height()) * this.cell);
		if (x0 >= x1 || y0 >= y1) {
			return;
		}
		if (fill != 0) {
			graphics.fill(x0, y0, x1, y1, fill);
		}
		graphics.fill(x0, y0, x1, y0 + 1, edge);
		graphics.fill(x0, y1 - 1, x1, y1, edge);
		graphics.fill(x0, y0, x0 + 1, y1, edge);
		graphics.fill(x1 - 1, y0, x1, y1, edge);
	}

	/** Clicking a square moves the wall's area so its middle is there; the view follows. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		int gx = gridX();
		int gy = gridY();
		double mx = event.x();
		double my = event.y();
		if (mx >= gx && my >= gy && mx < gx + this.columns * this.cell && my < gy + this.rows * this.cell) {
			int cx = this.viewX + (int) ((mx - gx) / this.cell);
			int cz = this.viewZ + (int) ((my - gy) / this.cell);
			this.originX = cx - (this.open.width() - 1) / 2;
			this.originZ = cz - (this.open.height() - 1) / 2;
			this.updateBuildButton();
			int oldX = this.viewX;
			int oldZ = this.viewZ;
			this.centerView();
			if (oldX != this.viewX || oldZ != this.viewZ) {
				this.sampleTerrain();
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** 3D Maps' start level for the whole wall. */
	private final class StartYSlider extends AbstractSliderButton {
		StartYSlider(int x, int y, int width, int height) {
			super(x, y, width, height, CommonComponents.EMPTY, initial(MapWallScreen.this.open.maps3d(), MapWallScreen.this.startY));
			this.updateMessage();
		}

		private static int range(MapWallPayloads.Maps3D m) {
			return m.maxY() - m.minY();
		}

		private static double initial(MapWallPayloads.Maps3D m, int startY) {
			return range(m) == 0 ? 0 : (startY - m.minY()) / (double) range(m);
		}

		private int range() {
			return range(MapWallScreen.this.open.maps3d());
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("sotatweaks.mapwall.starty", MapWallScreen.this.startY));
		}

		@Override
		protected void applyValue() {
			int y = MapWallScreen.this.open.maps3d().minY() + (int) Math.round(this.value * range());
			if (y != MapWallScreen.this.startY) {
				MapWallScreen.this.startY = y;
				MapWallScreen.this.sendSettings();
			}
		}
	}
}
