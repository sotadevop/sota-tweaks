package io.github.sotadevop.sotatweaks.client.mixin.elytraslot;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A slot's position is final in vanilla; the creative inventory needs to move the elytra slot. */
@Mixin(Slot.class)
public interface SlotAccessor {
	@Mutable
	@Accessor("x")
	void sotatweaks$setX(int x);

	@Mutable
	@Accessor("y")
	void sotatweaks$setY(int y);
}
