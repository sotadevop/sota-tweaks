package io.github.sotadevop.sotatweaks.client.mixin.sleep;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.sleep.SleepChoice;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sleep choice: two buttons above "Leave Bed"; the chosen one is pressed in (inactive). */
@Mixin(InBedChatScreen.class)
public abstract class InBedChatScreenMixin extends ChatScreen {
	/** Kept while lying in bed; reset when a new sleep starts (night when it is bright). */
	@Unique
	private static Boolean sotatweaks$night;

	private InBedChatScreenMixin(String initial, boolean draft) {
		super(initial, draft);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void sotatweaks$choiceButtons(CallbackInfo ci) {
		if (!SotaTweaksConfig.get().sleep.enabled || this.minecraft.level == null) {
			return;
		}
		if (sotatweaks$night == null || this.minecraft.player == null || this.minecraft.player.getSleepTimer() < 2) {
			sotatweaks$night = !SleepChoice.isDark(this.minecraft.level);
		}
		ClientPlayNetworking.send(new SleepChoice.Payload(sotatweaks$night));
		int y = this.height - 64;
		Button morning = Button.builder(Component.translatable("sotatweaks.sleep.morning"), b -> sotatweaks$choose(false))
				.bounds(this.width / 2 - 100, y, 98, 20).build();
		Button night = Button.builder(Component.translatable("sotatweaks.sleep.night"), b -> sotatweaks$choose(true))
				.bounds(this.width / 2 + 2, y, 98, 20).build();
		morning.active = sotatweaks$night;
		night.active = !sotatweaks$night;
		this.addRenderableWidget(morning);
		this.addRenderableWidget(night);
	}

	@Unique
	private void sotatweaks$choose(boolean night) {
		sotatweaks$night = night;
		this.rebuildWidgets();
	}
}
