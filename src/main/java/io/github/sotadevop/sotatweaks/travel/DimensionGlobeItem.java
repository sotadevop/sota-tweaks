package io.github.sotadevop.sotatweaks.travel;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Right-click opens the waypoint screen (on the client; set by the client entrypoint). */
public class DimensionGlobeItem extends Item {
	/** Opens the globe screen; replaced by the client. */
	public static Runnable openScreen = () -> {
	};

	public DimensionGlobeItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!SotaTweaksConfig.get().dimensionGlobe.enabled) {
			if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
				serverPlayer.sendOverlayMessage(Component.translatable("sotatweaks.disabled"));
			}
			return InteractionResult.FAIL;
		}
		if (level.isClientSide()) {
			openScreen.run();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("item.sotatweaks.dimension_globe.tooltip").withStyle(ChatFormatting.GRAY));
	}
}
