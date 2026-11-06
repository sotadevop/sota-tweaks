package io.github.sotadevop.sotatweaks.mixin.equipment;

import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlots;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Equipment Slots: unlocking, death drops, and the turtle shell's water breathing from the headgear slot. */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Shadow
	private void turtleHelmetTick() {
	}

	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void sotatweaks$dropExtraSlots(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player) {
			ExtraSlots.dropOnDeath(player, level);
		}
	}

	/**
	 * Vanilla gives 10 seconds of Water Breathing every tick while a turtle shell is worn out of
	 * the water, so the timer refills whenever you surface. Same here for the headgear slot,
	 * unless a turtle shell is already worn as a helmet (vanilla handles that one).
	 */
	/** Twice a second, unlocks the slots the player has found an item for. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void sotatweaks$checkUnlocks(CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player && player.tickCount % 10 == 0) {
			ExtraSlots.checkUnlocks(player);
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void sotatweaks$turtleShellHeadgear(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (player.level().isClientSide()
				|| !ExtraSlot.HEADGEAR.getIfEnabled(player).is(Items.TURTLE_HELMET)
				|| player.getItemBySlot(EquipmentSlot.HEAD).is(Items.TURTLE_HELMET)
				|| player.isEyeInFluid(FluidTags.WATER)) {
			return;
		}
		this.turtleHelmetTick();
	}

	/**
	 * Elytra minimum height: the elytra only opens with at least {@code elytraMinHeight} blocks of free
	 * space below the player, so a jump or a 1-block drop doesn't open it by accident. Runs on both
	 * sides (the client starts gliding first, the server checks again).
	 */
	@Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$elytraMinHeight(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		io.github.sotadevop.sotatweaks.SotaTweaksConfig.EquipmentSlots config = io.github.sotadevop.sotatweaks.SotaTweaksConfig.get().equipmentSlots;
		int height = config.elytraMinHeight;
		if (height <= 0) {
			return;
		}
		Player player = (Player) (Object) this;
		net.minecraft.world.phys.AABB box = player.getBoundingBox();
		net.minecraft.world.phys.AABB below = new net.minecraft.world.phys.AABB(box.minX, box.minY - height, box.minZ, box.maxX, box.minY, box.maxZ);
		if (!player.level().noCollision(player, below)) {
			cir.setReturnValue(false);
		}
	}
}
