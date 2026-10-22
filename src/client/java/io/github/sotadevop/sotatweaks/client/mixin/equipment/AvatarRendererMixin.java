package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Equipment Slots: copies the elytra slot's item into the player's render state every frame. Render
 * states are reused between frames, so it is always set, to EMPTY when there is nothing to draw.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void sotatweaks$extractElytraSlot(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		ItemStack wings = avatar instanceof Player player ? EquipmentSlotsClient.wingsFor(player) : ItemStack.EMPTY;
		((FabricRenderState) state).setData(EquipmentSlotsClient.WINGS, wings);
	}
}
