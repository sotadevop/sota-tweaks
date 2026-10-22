package io.github.sotadevop.sotatweaks.client.mixin.equipment;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Access to LivingEntityRenderer.addLayer, to add the light-at-hip layer to the player renderer. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
	@SuppressWarnings("rawtypes")
	@Invoker("addLayer")
	boolean sotatweaks$addLayer(RenderLayer layer);
}
