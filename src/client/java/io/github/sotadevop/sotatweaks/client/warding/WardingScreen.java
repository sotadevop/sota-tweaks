package io.github.sotadevop.sotatweaks.client.warding;

import io.github.sotadevop.sotatweaks.client.gui.Skin;
import io.github.sotadevop.sotatweaks.warding.WardSettings;
import io.github.sotadevop.sotatweaks.warding.WardingPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * The Warding Stone's screen: how far the protected box reaches on each axis (the outline in the
 * world follows the sliders) and which block the stone looks like. Sent to the server when closed
 * and when a camouflage is picked.
 */
public class WardingScreen extends Screen {
	private static final int PAD = 7;
	private static final int WIDTH = 220;
	private static final int ROW = 24;
	private static final int LABEL = 0xFF404040;
	private static final int DIM = 0xFF808080;

	private final BlockPos pos;
	private WardSettings settings;
	private int left;
	private int top;
	private int panelHeight;

	public WardingScreen(BlockPos pos, WardSettings settings) {
		super(Component.translatable("block.sotatweaks.warding_stone"));
		this.pos = pos;
		this.settings = settings;
	}

	public BlockPos pos() {
		return this.pos;
	}

	public WardSettings settings() {
		return this.settings;
	}

	/** From the camouflage list: the new look, sent right away. */
	void setCamouflage(Optional<Identifier> camouflage) {
		this.settings = this.settings.withCamouflage(camouflage);
		this.send();
	}

	private void send() {
		ClientPlayNetworking.send(new WardingPayloads.Update(this.pos, this.settings));
	}

	@Override
	protected void init() {
		this.panelHeight = 24 + 3 * ROW + 28 + 28;
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - this.panelHeight) / 2;
		int x = this.left + PAD;
		int w = WIDTH - 2 * PAD;
		int y = this.top + 22;
		for (Axis axis : Axis.values()) {
			SizeSlider slider = new SizeSlider(x, y, w, 20, axis);
			slider.setTooltip(Tooltip.create(Component.translatable("sotatweaks.warding." + axis.key + ".description")));
			this.addRenderableWidget(slider);
			y += ROW;
		}
		// The camouflage row: icon and name are drawn left of the button.
		this.addRenderableWidget(Button.builder(Component.translatable("sotatweaks.warding.change"),
						b -> this.minecraft.setScreenAndShow(new CamouflageScreen(this)))
				.bounds(this.left + WIDTH - PAD - 70, y + 4, 70, 20)
				.tooltip(Tooltip.create(Component.translatable("sotatweaks.warding.camouflage.description")))
				.build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
				.bounds(x, this.top + this.panelHeight - PAD - 20, w, 20)
				.build());
	}

	private Block camouflage() {
		return this.settings.camouflage().flatMap(BuiltInRegistries.BLOCK::getOptional).orElse(null);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		Skin.get().window(graphics, this.left, this.top, WIDTH, this.panelHeight);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(this.font, this.title, this.left + PAD + 1, this.top + PAD - 1, LABEL, false);
		Component size = Component.translatable("sotatweaks.warding.size", 2 * this.settings.x() + 1, 2 * this.settings.y() + 1,
				2 * this.settings.z() + 1);
		graphics.text(this.font, size, this.left + WIDTH - PAD - this.font.width(size), this.top + PAD - 1, DIM, false);

		int y = this.top + 22 + 3 * ROW + 4;
		Block camouflage = camouflage();
		Skin.get().slot(graphics, this.left + PAD, y + 1);
		if (camouflage != null) {
			graphics.item(new ItemStack(camouflage), this.left + PAD + 1, y + 2);
		}
		Component name = camouflage != null ? camouflage.getName() : Component.translatable("sotatweaks.warding.own_look");
		graphics.text(this.font, Component.translatable("sotatweaks.warding.looks_like"), this.left + PAD + 22, y + 2, DIM, false);
		graphics.text(this.font, name, this.left + PAD + 22, y + 12, LABEL, false);
	}

	@Override
	public void onClose() {
		this.send();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private enum Axis {
		X("x"), Y("y"), Z("z");

		final String key;

		Axis(String key) {
			this.key = key;
		}
	}

	/** 0 to 128 blocks from the stone, to both sides. */
	private final class SizeSlider extends AbstractSliderButton {
		private final Axis axis;

		SizeSlider(int x, int y, int width, int height, Axis axis) {
			super(x, y, width, height, Component.empty(), get(WardingScreen.this.settings, axis) / (double) WardSettings.MAX);
			this.axis = axis;
			this.updateMessage();
		}

		private static int get(WardSettings settings, Axis axis) {
			return switch (axis) {
				case X -> settings.x();
				case Y -> settings.y();
				case Z -> settings.z();
			};
		}

		private int blocks() {
			return (int) Math.round(this.value * WardSettings.MAX);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable("sotatweaks.warding." + this.axis.key, this.blocks()));
		}

		@Override
		protected void applyValue() {
			WardSettings s = WardingScreen.this.settings;
			int v = this.blocks();
			WardingScreen.this.settings = switch (this.axis) {
				case X -> s.withSize(v, s.y(), s.z());
				case Y -> s.withSize(s.x(), v, s.z());
				case Z -> s.withSize(s.x(), s.y(), v);
			};
		}
	}
}
