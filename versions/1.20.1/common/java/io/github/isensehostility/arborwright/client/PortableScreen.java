package io.github.isensehostility.arborwright.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A screen whose methods look the same in every version of Minecraft. */
abstract class PortableScreen extends Screen {
	PortableScreen(Component title) {
		super(title);
	}

	abstract void paint(Canvas canvas, int mouseX, int mouseY);

	/** Returns whether there was something to click on. */
	abstract boolean onClick(double x, double y, int button);

	/** Returns whether there was something to scroll. */
	abstract boolean onScroll(double x, double y, double amount);

	/** Returns whether the key means something here. */
	abstract boolean onKey(int key);

	/** The sound of a button. */
	static void click() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		this.paint(new Canvas(graphics, this.font), mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		return this.onClick(x, y, button) || super.mouseClicked(x, y, button);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double amount) {
		return this.onScroll(x, y, amount) || super.mouseScrolled(x, y, amount);
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		return this.onKey(key) || super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
