package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Equipment Slots: a carved pumpkin in the headgear slot still darkens the view in first person,
 * like one worn as a helmet. Vanilla draws the overlay that an item's equippable component names
 * for each worn item; this adds the headgear's, right after vanilla's (before the frozen effect).
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Shadow
	private void extractTextureOverlay(GuiGraphicsExtractor graphics, Identifier texture, float alpha) {
	}

	@Inject(method = "extractCameraOverlays", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;getTicksFrozen()I"))
	private void sotatweaks$headgearOverlay(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || !minecraft.options.getCameraType().isFirstPerson()) {
			return;
		}
		ItemStack headgear = EquipmentSlotsClient.headgearFor(player);
		Equippable equippable = headgear.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != EquipmentSlot.HEAD || equippable.cameraOverlay().isEmpty()) {
			return;
		}
		Identifier overlay = equippable.cameraOverlay().get();
		ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
		Equippable helmetEquippable = helmet.get(DataComponents.EQUIPPABLE);
		if (helmetEquippable != null && helmetEquippable.cameraOverlay().filter(overlay::equals).isPresent()) {
			return; // Vanilla already drew the same overlay for the helmet.
		}
		this.extractTextureOverlay(graphics, overlay.withPath(path -> "textures/" + path + ".png"), 1.0f);
	}
}
