package io.github.isensehostility.arborwright.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Since 26.2, the open screen is kept somewhere else. */
final class Screens {
	private Screens() {
	}

	static boolean isOpen() {
		return Minecraft.getInstance().screen != null;
	}

	static void open(Screen screen) {
		Minecraft.getInstance().setScreen(screen);
	}
}
