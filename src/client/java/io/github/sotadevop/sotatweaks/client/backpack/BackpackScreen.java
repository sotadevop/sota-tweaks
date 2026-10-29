package io.github.sotadevop.sotatweaks.client.backpack;

/** Implemented by container screens (through a mixin): how the backpack panel is laid out there. */
public interface BackpackScreen {
	/** The panel's texture parts, or null if this screen shows no backpack. */
	BackpackPanel.Spec sotatweaks$backpackSpec();

	/** True when the backpack rows go below the main rows (the hotbar moves down); false: to the side. */
	boolean sotatweaks$backpackBelow();

	/** Whether a mouse position (relative to the window) is on the backpack rows or the hotbar under them. */
	boolean sotatweaks$isOnBackpack(double x, double y);

	/** Whether the side strip should go left of the window (the right side is used otherwise). */
	boolean sotatweaks$preferLeft();

	/** A mouse press from the mouse handler; true if the backpack's sort button used it. */
	boolean sotatweaks$pressBackpack(double mouseX, double mouseY, int button);
}
