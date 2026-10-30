package io.github.sotadevop.sotatweaks.mixin.sleep;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.sleep.SleepChoice;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Sleep choice: the night is skipped to the chosen time; sleeping until night keeps the weather. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSleepMixin {
	@Unique
	private boolean sotatweaks$toNight;

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/clock/ServerClockManager;moveToTimeMarker(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/clock/ServerClockManager$MoveResult;"))
	private ServerClockManager.MoveResult sotatweaks$chosenTime(ServerClockManager clocks, Holder<WorldClock> clock,
			ResourceKey<ClockTimeMarker> marker, Operation<ServerClockManager.MoveResult> original) {
		this.sotatweaks$toNight = SotaTweaksConfig.get().sleep.enabled && marker == ClockTimeMarkers.WAKE_UP_FROM_SLEEP
				&& SleepChoice.takeNight((ServerLevel) (Object) this);
		io.github.sotadevop.sotatweaks.SotaTweaks.LOGGER.info("[sleep] skipping to {}", this.sotatweaks$toNight ? "night" : marker.identifier());
		return original.call(clocks, clock, this.sotatweaks$toNight ? ClockTimeMarkers.NIGHT : marker);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;resetWeatherCycle()V"))
	private void sotatweaks$keepWeather(ServerLevel level, Operation<Void> original) {
		if (!this.sotatweaks$toNight) {
			original.call(level);
		}
	}
}
