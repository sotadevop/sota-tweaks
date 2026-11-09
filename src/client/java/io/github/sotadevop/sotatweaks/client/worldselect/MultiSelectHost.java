package io.github.sotadevop.sotatweaks.client.worldselect;

/** Implemented by the world selection screen (mixin), so its list entries can reach the state. */
public interface MultiSelectHost {
	MultiSelect sotatweaks$multiSelect();

	/** Updates the buttons after the ticked worlds changed. */
	void sotatweaks$refresh();
}
