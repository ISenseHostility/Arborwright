package io.github.isensehostility.arborwright.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A screen whose methods look the same in every version of Minecraft. */
abstract class PortableScreen extends ScreenBase {
	PortableScreen(Component title) {
		super(title);
	}

	/** Returns whether there was something to click on. */
	abstract boolean onClick(double x, double y, int button);

	/** Returns whether there was something to scroll. */
	abstract boolean onScroll(double x, double y, double amount);

	/** Returns whether the key means something here. */
	abstract boolean onKey(int key);

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		return this.onClick(event.x(), event.y(), event.button()) || super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double amount) {
		return this.onScroll(x, y, amount) || super.mouseScrolled(x, y, sideways, amount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return this.onKey(event.key()) || super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
