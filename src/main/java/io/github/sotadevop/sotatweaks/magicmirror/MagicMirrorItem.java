package io.github.sotadevop.sotatweaks.magicmirror;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;

import java.util.function.Consumer;

/**
 * Right-click: teleports you to where you would respawn. Never used up, no cooldown, works from
 * every dimension.
 *
 * <p>The destination comes from the game's own respawn logic ({@code findRespawnPositionAndUseSpawnBlock}),
 * so it behaves exactly like dying: your bed or charged respawn anchor, or world spawn if you have
 * none or it was destroyed or blocked. {@code false} tells the game not to use up an anchor charge.
 */
public class MagicMirrorItem extends Item {
	public MagicMirrorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		// The client only plays the arm swing; the server decides and teleports.
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		if (!SotaTweaksConfig.get().magicMirror.enabled) {
			serverPlayer.sendOverlayMessage(Component.translatable("item.sotatweaks.magic_mirror.disabled"));
			return InteractionResult.FAIL;
		}

		TeleportTransition home = serverPlayer.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
		playSound(serverPlayer);
		ServerPlayer arrived = serverPlayer.teleport(home);
		if (arrived != null) {
			arrived.resetFallDistance();
			playSound(arrived);
		}
		if (home.missingRespawnBlock()) {
			serverPlayer.sendOverlayMessage(Component.translatable("item.sotatweaks.magic_mirror.no_home"));
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	private static void playSound(ServerPlayer player) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
	}

	@Override
	@SuppressWarnings("deprecation") // Still the way vanilla items add tooltip lines in 26.3.
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("item.sotatweaks.magic_mirror.tooltip").withStyle(ChatFormatting.GRAY));
	}
}
