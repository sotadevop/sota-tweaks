package io.github.sotadevop.sotatweaks.client.worldselect;

/** Implemented by the world selection screen (mixin), so its list entries can reach the state. */
public interface MultiSelectHost {
	MultiSelect sotatweaks$multiSelect();

	/** Updates the buttons after the ticked worlds changed. */
	void sotatweaks$refresh();

	/**
	 * The Delete key: opens the same confirmation as the delete button (Delete (n) in select mode,
	 * vanilla's delete otherwise). Never deletes directly. Returns whether a confirmation opened.
	 */
	boolean sotatweaks$deleteKey(net.minecraft.client.input.KeyEvent event);
}
