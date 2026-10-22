package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import io.github.sotadevop.sotatweaks.client.equipment.LightAtHipLayer;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Equipment Slots: copies the elytra and light slots into the player's render state every frame,
 * and adds the layer that draws the light at the hip. Render states are reused between frames, so
 * they are always set, to empty when there is nothing to draw.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@SuppressWarnings({"unchecked", "rawtypes"})
	@Inject(method = "<init>", at = @At("TAIL"))
	private void sotatweaks$addLightLayer(CallbackInfo ci) {
		AvatarRenderer renderer = (AvatarRenderer) (Object) this;
		((LivingEntityRendererInvoker) renderer).sotatweaks$addLayer(new LightAtHipLayer(renderer));
	}

	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void sotatweaks$extractSlots(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		Player player = avatar instanceof Player p ? p : null;
		ItemStack wings = player != null ? EquipmentSlotsClient.wingsFor(player) : ItemStack.EMPTY;
		FabricRenderState data = (FabricRenderState) state;
		data.setData(EquipmentSlotsClient.WINGS, wings);

		ItemStackRenderState light = data.getData(LightAtHipLayer.LIGHT);
		if (light == null) {
			light = new ItemStackRenderState();
			data.setData(LightAtHipLayer.LIGHT, light);
		}
		ItemStack lightItem = player != null ? ExtraSlot.LIGHT.getIfEnabled(player) : ItemStack.EMPTY;
		if (lightItem.isEmpty()) {
			light.clear();
		} else {
			Minecraft.getInstance().getItemModelResolver().updateForLiving(light, lightItem, ItemDisplayContext.FIXED, avatar);
		}
	}
}
