package io.github.sotadevop.sotatweaks.warding;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** The Warding Stone's item; its tooltip shows the area and camouflage it will place with. */
public class WardingStoneItem extends BlockItem {
	public WardingStoneItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("block.sotatweaks.warding_stone.tooltip").withStyle(ChatFormatting.GRAY));
		WardSettings settings = stack.getOrDefault(WardingStone.SETTINGS, WardSettings.DEFAULT);
		lines.accept(Component.translatable("block.sotatweaks.warding_stone.area", 2 * settings.x() + 1, 2 * settings.y() + 1,
				2 * settings.z() + 1).withStyle(ChatFormatting.GRAY));
		settings.camouflage().flatMap(BuiltInRegistries.BLOCK::getOptional).ifPresent(block -> lines.accept(
				Component.translatable("block.sotatweaks.warding_stone.looks_like", block.getName()).withStyle(ChatFormatting.GRAY)));
	}
}
