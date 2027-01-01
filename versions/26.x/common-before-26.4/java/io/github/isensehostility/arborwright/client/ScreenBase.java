package io.github.isensehostility.arborwright.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** Since 26.4, a screen has to ask where the mouse is. */
abstract class ScreenBase extends Screen {
	ScreenBase(Component title) {
		super(title);
	}

	abstract void paint(Canvas canvas, int mouseX, int mouseY);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		this.paint(new Canvas(graphics, this.font), mouseX, mouseY);
	}

	/** The sound of a button. */
	static void click() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
	}

	static void blit(GuiGraphicsExtractor graphics, Identifier image, int x, int y, int size, int fileSize) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, image, x, y, 0, 0, size, size, fileSize, fileSize, fileSize, fileSize);
	}
}
