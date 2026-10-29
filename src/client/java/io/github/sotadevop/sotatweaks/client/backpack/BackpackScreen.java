package io.github.sotadevop.sotatweaks.client.backpack;

/** Implemented by container screens (through a mixin): how the backpack panel is laid out there. */
public interface BackpackScreen {
	/** The panel's texture parts, or null if this screen shows no backpack. */
	BackpackPanel.Spec sotatweaks$backpackSpec();

	/** True when the window grew to hold the backpack rows; false when they go to the side. */
	boolean sotatweaks$backpackBelow();

	/** The window height without the backpack section. */
	int sotatweaks$baseHeight();
}
