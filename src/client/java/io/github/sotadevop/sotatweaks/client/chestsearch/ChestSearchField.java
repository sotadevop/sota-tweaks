package io.github.sotadevop.sotatweaks.client.chestsearch;

import net.minecraft.client.gui.components.EditBox;

/** Implemented by container screens (through a mixin): their search field, or null. For tests. */
public interface ChestSearchField {
	EditBox sotatweaks$searchField();
}
