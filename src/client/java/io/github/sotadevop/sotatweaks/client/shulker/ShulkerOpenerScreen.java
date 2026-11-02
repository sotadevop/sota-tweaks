package io.github.sotadevop.sotatweaks.client.shulker;

/** Implemented by container screens (through a mixin): opening a shulker box from its slot. */
public interface ShulkerOpenerScreen {
	/** A mouse press from the mouse handler; true if it opened a shulker box. */
	boolean sotatweaks$openShulker(int button);
}
