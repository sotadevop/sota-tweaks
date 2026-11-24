package io.github.sotadevop.sotatweaks.client.linked;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.world.level.block.FenceGateBlock;

/** Client part of Linked Doors & Gates: the seamless look of closed gate rows. */
public final class LinkedClient {
	private LinkedClient() {
	}

	public static void register() {
		ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register((model, ctx) ->
				ctx.state().getBlock() instanceof FenceGateBlock && !ctx.state().getValue(FenceGateBlock.OPEN)
						? new SeamlessGateModel(model) : model));
	}
}
