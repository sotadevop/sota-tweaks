package io.github.sotadevop.sotatweaks.client.chestsearch;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;

/** Implemented by container screens (through a mixin): their search field, or null. For tests. */
public interface ChestSearchField {
	EditBox sotatweaks$searchField();

	/** The "x" button that clears the field, or null. */
	Button sotatweaks$clearButton();
}
