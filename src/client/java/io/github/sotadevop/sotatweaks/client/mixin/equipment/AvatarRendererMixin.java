package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import io.github.sotadevop.sotatweaks.client.backpack.BackpackLayer;
import io.github.sotadevop.sotatweaks.client.equipment.EquipmentSlotsClient;
import io.github.sotadevop.sotatweaks.client.equipment.LightAtHipLayer;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import io.github.sotadevop.sotatweaks.equipment.GearVisibility;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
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
		((LivingEntityRendererInvoker) renderer).sotatweaks$addLayer(new LightAtHipLayer(renderer, LightAtHipLayer.LIGHT, LightAtHipLayer.RIGHT));
		((LivingEntityRendererInvoker) renderer).sotatweaks$addLayer(new LightAtHipLayer(renderer, LightAtHipLayer.TOTEM, LightAtHipLayer.LEFT));
		((LivingEntityRendererInvoker) renderer).sotatweaks$addLayer(new BackpackLayer(renderer));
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

		prepare(data, LightAtHipLayer.LIGHT, player != null ? GearVisibility.toDraw(player, ExtraSlot.LIGHT) : ItemStack.EMPTY, avatar);
		prepare(data, LightAtHipLayer.TOTEM, player != null ? GearVisibility.toDraw(player, ExtraSlot.TOTEM) : ItemStack.EMPTY, avatar);
		prepare(data, BackpackLayer.BACKPACK, player != null ? GearVisibility.toDraw(player, ExtraSlot.BACKPACK) : ItemStack.EMPTY, avatar);
	}

	/** Updates (or clears) the item render state stored under a key, creating it the first time. */
	private static void prepare(FabricRenderState data, RenderStateDataKey<ItemStackRenderState> key, ItemStack stack, Avatar avatar) {
		ItemStackRenderState state = data.getData(key);
		if (state == null) {
			state = new ItemStackRenderState();
			data.setData(key, state);
		}
		if (stack.isEmpty()) {
			state.clear();
		} else {
			Minecraft.getInstance().getItemModelResolver().updateForLiving(state, stack, ItemDisplayContext.FIXED, avatar);
		}
	}
}
