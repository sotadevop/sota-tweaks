package io.github.sotadevop.sotatweaks.pearl;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * An ender pearl that is never used up. The throw is vanilla's EnderpearlItem.use without the last
 * step (taking one from the stack), so it throws a real ender pearl entity: same speed, the same
 * teleport, the same 5 points of fall damage on landing (and the endermite chance), and the 1 second
 * cooldown from the item's use_cooldown component.
 */
public class PermanentPearlItem extends Item {
	public PermanentPearlItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!SotaTweaksConfig.get().permanentPearl.enabled) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("item.sotatweaks.permanent_ender_pearl.disabled"));
			}
			return InteractionResult.FAIL;
		}
		ItemStack stack = player.getItemInHand(hand);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_PEARL_THROW,
				SoundSource.NEUTRAL, 0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
		if (level instanceof ServerLevel serverLevel) {
			// The thrown entity gets a copy of the stack, only to show our texture in flight.
			Projectile.spawnProjectileFromRotation(ThrownEnderpearl::new, serverLevel, stack, player, 0f, 1.5f, 1f);
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation") // Still the way vanilla items add tooltip lines in 26.3.
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("item.sotatweaks.permanent_ender_pearl.tooltip").withStyle(ChatFormatting.GRAY));
	}
}
