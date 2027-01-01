package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Compat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Draws on a screen in the same way in every version of Minecraft. */
final class Canvas {
	private final GuiGraphicsExtractor graphics;
	private final Font font;

	Canvas(GuiGraphicsExtractor graphics, Font font) {
		this.graphics = graphics;
		this.font = font;
	}

	void fill(int left, int top, int right, int bottom, int color) {
		this.graphics.fill(left, top, right, bottom, color);
	}

	void text(Component text, int x, int y, int color, boolean shadow) {
		this.graphics.text(this.font, text, x, y, color, shadow);
	}

	int width(Component text) {
		return this.font.width(text);
	}

	void item(ItemStack stack, int x, int y) {
		this.graphics.item(stack, x, y);
	}

	/** Text that has to be on top of an item. */
	void badge(Component text, int x, int y, int color) {
		this.graphics.nextStratum();
		this.text(text, x, y, color, true);
	}

	/** Draws one of our pictures, which has this size in its file, at another size. */
	void image(String path, int x, int y, int size, int fileSize) {
		ScreenBase.blit(this.graphics, Compat.id(path), x, y, size, fileSize);
	}

	void clip(int left, int top, int right, int bottom) {
		this.graphics.enableScissor(left, top, right, bottom);
	}

	void unclip() {
		this.graphics.disableScissor();
	}

	void tooltip(Component text, int mouseX, int mouseY) {
		this.graphics.setTooltipForNextFrame(this.font, text, mouseX, mouseY);
	}
}
