package io.github.sotadevop.sotatweaks.rocket;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.equipment.Elytra;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A firework rocket for the elytra that is never used up.
 * <ul>
 * <li>While gliding: vanilla's boost, exactly as a rocket of flight duration {@link #FLIGHT_DURATION}
 * (vanilla's FireworkRocketItem.use without taking one from the stack).</li>
 * <li>On the ground or falling, with an elytra on (chest or elytra slot): launches you straight up,
 * high enough to open the elytra (press jump in the air, like after a normal jump).</li>
 * </ul>
 * The 1 second cooldown comes from the item's use_cooldown component.
 */
public class PermaRocketItem extends Item {
	/** The boost of a rocket crafted with 3 gunpowder, the one usually made for flying. */
	public static final int FLIGHT_DURATION = 3;
	/** Upward speed of the launch: about 10 blocks high. */
	private static final double LAUNCH_SPEED = 1.5;

	public PermaRocketItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!SotaTweaksConfig.get().permaRocket.enabled) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("item.sotatweaks.perma_rocket.disabled"));
			}
			return InteractionResult.FAIL;
		}
		if (player.isFallFlying()) {
			if (level instanceof ServerLevel serverLevel) {
				// A real (vanilla) rocket entity attached to the player, so boost and look are vanilla's.
				ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
				rocket.set(DataComponents.FIREWORKS, new Fireworks(FLIGHT_DURATION, List.of()));
				Projectile.spawnProjectile(new FireworkRocketEntity(level, rocket, player), serverLevel, rocket);
			}
			player.awardStat(Stats.ITEM_USED.get(this));
			return InteractionResult.SUCCESS;
		}
		if (!canGlide(player)) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("item.sotatweaks.perma_rocket.no_elytra"));
			}
			return InteractionResult.FAIL;
		}
		// The client moves its own player, so the launch is applied there; the server only adds sound and smoke.
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x, LAUNCH_SPEED, motion.z);
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
					SoundSource.PLAYERS, 1f, 1f);
			serverLevel.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY(), player.getZ(), 12, 0.2, 0.1, 0.2, 0.05);
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}

	/** An elytra in the chest slot or in the Equipment Slots' elytra slot. */
	private static boolean canGlide(Player player) {
		return player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER) || Elytra.canGlideWith(player);
	}

	@Override
	@SuppressWarnings("deprecation") // Still the way vanilla items add tooltip lines in 26.3.
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("item.sotatweaks.perma_rocket.tooltip").withStyle(ChatFormatting.GRAY));
	}
}
