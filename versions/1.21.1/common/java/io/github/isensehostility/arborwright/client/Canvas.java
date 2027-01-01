package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Compat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Draws on a screen in the same way in every version of Minecraft. */
final class Canvas {
	private final GuiGraphics graphics;
	private final Font font;

	Canvas(GuiGraphics graphics, Font font) {
		this.graphics = graphics;
		this.font = font;
	}

	void fill(int left, int top, int right, int bottom, int color) {
		this.graphics.fill(left, top, right, bottom, color);
	}

	void text(Component text, int x, int y, int color, boolean shadow) {
		this.graphics.drawString(this.font, text, x, y, color, shadow);
	}

	int width(Component text) {
		return this.font.width(text);
	}

	void item(ItemStack stack, int x, int y) {
		this.graphics.renderItem(stack, x, y);
	}

	/** Text that has to be on top of an item. */
	void badge(Component text, int x, int y, int color) {
		this.graphics.pose().pushPose();
		this.graphics.pose().translate(0, 0, 200);
		this.text(text, x, y, color, true);
		this.graphics.pose().popPose();
	}

	/** Draws one of our pictures, which has this size in its file, at another size. */
	void image(String path, int x, int y, int size, int fileSize) {
		this.graphics.blit(Compat.id(path), x, y, size, size, 0, 0, fileSize, fileSize, fileSize, fileSize);
	}

	void clip(int left, int top, int right, int bottom) {
		this.graphics.enableScissor(left, top, right, bottom);
	}

	void unclip() {
		this.graphics.disableScissor();
	}

	void tooltip(Component text, int mouseX, int mouseY) {
		this.graphics.renderTooltip(this.font, text, mouseX, mouseY);
	}
}
