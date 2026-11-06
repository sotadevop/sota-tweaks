package io.github.sotadevop.sotatweaks.client.mapwall;

import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.mapwall.MapWall;
import io.github.sotadevop.sotatweaks.mapwall.MapWallPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The map wall screen, in the same window style as the Dimension Globe and the Whistle: the map grid
 * (one square per map, the vanilla map grid) with the wall's area as a box you move by clicking, a
 * zoom choice, and what it costs. The player and the wall's old area are marked.
 */
public class MapWallScreen extends Screen {
	private static final int PAD = 7;
	private static final int HEADER = 24;
	private static final int FOOTER = 26;
	private static final int LABEL = 0xFF404040;
	private static final int DIM = 0xFF808080;
	private static final int SELECTION = 0x6040A0FF;
	private static final int SELECTION_EDGE = 0xFF2060C0;
	private static final int OLD_AREA = 0xFFC0A020;
	private static final int PLAYER = 0xFFD03030;

	private final MapWallPayloads.Open open;
	private int originX;
	private int originZ;
	private int scale;
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private int cell;
	private int columns;
	private int rows;
	private int viewX;
	private int viewZ;

	public MapWallScreen(MapWallPayloads.Open open) {
		super(Component.translatable("sotatweaks.mapwall.title"));
		this.open = open;
		this.originX = open.originX();
		this.originZ = open.originZ();
		this.scale = open.scale();
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MapWallPayloads.Open.TYPE,
				(payload, context) -> Minecraft.getInstance().setScreenAndShow(new MapWallScreen(payload)));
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
		return this.panelHeight - HEADER - FOOTER;
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(320, this.width - 20);
		this.panelHeight = Math.min(230, this.height - 16);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;
		// Enough squares that the wall fits with room around it; at least 7 x 5.
		this.cell = Math.max(6, Math.min(gridW() / Math.max(this.open.width() + 4, 7), gridH() / Math.max(this.open.height() + 4, 5)));
		this.columns = gridW() / this.cell;
		this.rows = gridH() / this.cell;
		this.centerView();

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
		boolean free = this.open.cost() == 0 || this.minecraft.player != null && this.minecraft.player.isCreative();
		Button build = Button.builder(Component.translatable("sotatweaks.mapwall.build"), b -> {
					ClientPlayNetworking.send(new MapWallPayloads.Build(this.open.frame(), this.originX, this.originZ, this.scale));
					this.onClose();
				})
				.bounds(this.left + this.panelWidth - PAD - 90, footerY, 90, 18)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.mapwall.build.description")))
				.build();
		build.active = free || this.open.have() >= this.open.cost();
		this.addRenderableWidget(build);
	}

	/** Zooming out keeps the wall's middle where it is (as close as the bigger grid allows). */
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
		int line = (Skin.get().insetLight() & 0x00FFFFFF) | 0x40000000;
		for (int c = 1; c < this.columns; c++) {
			graphics.fill(gx + c * this.cell, gy, gx + c * this.cell + 1, gy + this.rows * this.cell, line);
		}
		for (int r = 1; r < this.rows; r++) {
			graphics.fill(gx, gy + r * this.cell, gx + this.columns * this.cell, gy + r * this.cell + 1, line);
		}
		// The wall's old area (only at the zoom it was made with).
		if (this.open.existing() && this.scale == this.open.scale()) {
			box(graphics, this.open.originX(), this.open.originZ(), OLD_AREA, 0);
		}
		box(graphics, this.originX, this.originZ, SELECTION_EDGE, SELECTION);
		// The player: a small square where he stands.
		int size2 = 128 << this.scale;
		double px = (this.open.playerX() + 64) / (double) size2 - this.viewX;
		double pz = (this.open.playerZ() + 64) / (double) size2 - this.viewZ;
		if (px >= 0 && pz >= 0 && px < this.columns && pz < this.rows) {
			int sx = gx + (int) (px * this.cell);
			int sy = gy + (int) (pz * this.cell);
			graphics.fill(sx - 2, sy - 2, sx + 2, sy + 2, PLAYER);
		}

		int footerY = this.top + this.panelHeight - FOOTER + 4;
		boolean creative = this.minecraft.player != null && this.minecraft.player.isCreative();
		Component cost = this.open.cost() == 0 || creative
				? Component.translatable("sotatweaks.mapwall.free")
				: Component.translatable("sotatweaks.mapwall.cost", this.open.cost(), this.open.have());
		int textX = this.left + PAD + 44;
		graphics.text(this.font, cost, textX, footerY + 5,
				this.open.have() >= this.open.cost() || creative ? LABEL : 0xFFB02020, false);
		if (mouseX >= gx && mouseY >= gy && mouseX < gx + this.columns * this.cell && mouseY < gy + this.rows * this.cell) {
			graphics.setTooltipForNextFrame(this.font, Component.translatable("sotatweaks.mapwall.click"), mouseX, mouseY);
		}
	}

	/** A box the size of the wall with its top-left map cell at (cx, cz). */
	private void box(GuiGraphicsExtractor graphics, int cx, int cz, int edge, int fill) {
		int x0 = gridX() + (cx - this.viewX) * this.cell;
		int y0 = gridY() + (cz - this.viewZ) * this.cell;
		int x1 = x0 + this.open.width() * this.cell + 1;
		int y1 = y0 + this.open.height() * this.cell + 1;
		int minX = gridX();
		int minY = gridY();
		int maxX = gridX() + this.columns * this.cell + 1;
		int maxY = gridY() + this.rows * this.cell + 1;
		x0 = Math.max(x0, minX);
		y0 = Math.max(y0, minY);
		x1 = Math.min(x1, maxX);
		y1 = Math.min(y1, maxY);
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
			this.centerView();
			return true;
		}
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
