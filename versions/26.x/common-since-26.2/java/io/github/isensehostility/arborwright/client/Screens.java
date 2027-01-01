package io.github.isensehostility.arborwright.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Before 26.2, the open screen was kept somewhere else. */
final class Screens {
	private Screens() {
	}

	static boolean isOpen() {
		return Minecraft.getInstance().gui.screen() != null;
	}

	static void open(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}
}
