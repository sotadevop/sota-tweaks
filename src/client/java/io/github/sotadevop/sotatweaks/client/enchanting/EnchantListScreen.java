package io.github.sotadevop.sotatweaks.client.enchanting;

/** Implemented by the enchanting screen (through a mixin): its list. */
public interface EnchantListScreen {
	EnchantList sotatweaks$enchantList();

	/** A mouse press from the mouse handler; true if the list or the picked offer used it. */
	boolean sotatweaks$press(double mouseX, double mouseY, int button);
}
