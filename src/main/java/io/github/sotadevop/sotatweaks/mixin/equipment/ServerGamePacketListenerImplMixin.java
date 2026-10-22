package io.github.sotadevop.sotatweaks.mixin.equipment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Equipment Slots: the creative inventory sends slot changes by slot number, and vanilla only
 * accepts numbers 1 to 45. The extra slots come after that, so the upper limit is raised to the
 * menu's last slot.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@ModifyConstant(method = "handleSetCreativeModeSlot", constant = @Constant(intValue = 45))
	private int sotatweaks$allowExtraSlots(int lastVanillaSlot) {
		return Math.max(lastVanillaSlot, this.player.inventoryMenu.slots.size() - 1);
	}
}
