package io.github.isensehostility.arborwright.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** Before 26.4, a screen was told where the mouse is. */
abstract class ScreenBase extends Screen {
	ScreenBase(Component title) {
		super(title);
	}

	abstract void paint(Canvas canvas, int mouseX, int mouseY);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		this.paint(new Canvas(graphics, this.font), graphics.mouseX(), graphics.mouseY());
	}

	/** The sound of a button. */
	static void click() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}

	static void blit(GuiGraphicsExtractor graphics, Identifier image, int x, int y, int size, int fileSize) {
		graphics.blit(GuiPipeline.TEXTURED, image, x, y, 0, 0, size, size, fileSize, fileSize, fileSize, fileSize);
	}
}
