package io.github.isensehostility.arborwright.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.StaffAction;
import io.github.isensehostility.arborwright.StaffData;
import io.github.isensehostility.arborwright.StaffItem;
import io.github.isensehostility.arborwright.TreeKinds;
import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The menu of the staff: kinds of trees on the left, and the shapes of the picked kind on the right. */
final class StaffScreen extends PortableScreen {
	private static final int WIDTH = 312, HEIGHT = 208;
	/** The list of kinds. */
	private static final int SLOT = 20, COLUMNS = 3, ROWS = 7, KINDS_X = 10, KINDS_Y = 26;
	/** The pictures of the shapes. */
	private static final int CARD_W = 55, CARD_H = 73, CARDS = 4, CARDS_X = 82, CARDS_Y = 26, PICTURE = 48, FILE = 96;
	private static final int BUTTON_Y = 182, BUTTON_H = 16;

	private static final int EDGE = 0xFF1B120C, WOOD = 0xFF4A3322, WOOD_LIGHT = 0xFF6E4D31, WOOD_DARK = 0xFF35241A, WELL = 0xFF241811;
	private static final int PICKED = 0xFFF2C14E, HOVER = 0xFF8A6440, CARD = 0xFF7FB7C9, CARD_LOW = 0xFF9CCB8B;
	private static final int TEXT = 0xFFF4E6C8, TEXT_DIM = 0xFFB79F80, TEXT_NONE = 0xFFE0705A;

	private final List<TreeKind> kinds = TreeKinds.all();
	private TreeKind kind;
	private TreeShape shape;
	private int firstRow;
	private int left;
	private int top;

	StaffScreen(ItemStack staff) {
		super(Component.translatable("item.arborwright.staff"));
		this.kind = StaffData.kind(staff);
		this.shape = StaffData.shape(staff);
		if (this.kind == null) {
			this.kind = this.firstWithSaplings();
			this.shape = null;
		}
		this.scrollTo(this.kinds.indexOf(this.kind) / COLUMNS - ROWS + 1);
	}

	/** So that the menu opens with something that the player can place. */
	private TreeKind firstWithSaplings() {
		for (TreeKind kind : this.kinds) {
			if (this.carried(kind) > 0) {
				return kind;
			}
		}
		return this.kinds.get(0);
	}

	private int lastRow() {
		return Math.max(0, (this.kinds.size() + COLUMNS - 1) / COLUMNS - ROWS);
	}

	private void scrollTo(int row) {
		this.firstRow = Math.max(0, Math.min(this.lastRow(), row));
	}

	private static Player player() {
		return Minecraft.getInstance().player;
	}

	private static int loaded(TreeKind kind) {
		return StaffData.count(StaffItem.held(player()), kind);
	}

	private int carried(TreeKind kind) {
		Inventory inventory = player().getInventory();
		int count = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).is(TreeKinds.sapling(kind))) {
				count += inventory.getItem(i).getCount();
			}
		}
		return count;
	}

	private static boolean isIn(double x, double y, int left, int top, int width, int height) {
		return x >= left && y >= top && x < left + width && y < top + height;
	}

	/** The number of the kind at this spot, or -1. */
	private int kindAt(double x, double y) {
		if (!isIn(x, y, this.left + KINDS_X, this.top + KINDS_Y, COLUMNS * SLOT, ROWS * SLOT)) {
			return -1;
		}
		int index = ((int) y - this.top - KINDS_Y) / SLOT * COLUMNS + ((int) x - this.left - KINDS_X) / SLOT + this.firstRow * COLUMNS;
		return index < this.kinds.size() ? index : -1;
	}

	private int shapeAt(double x, double y) {
		if (!isIn(x, y, this.left + CARDS_X, this.top + CARDS_Y, CARDS * CARD_W, 2 * CARD_H)) {
			return -1;
		}
		int index = ((int) y - this.top - CARDS_Y) / CARD_H * CARDS + ((int) x - this.left - CARDS_X) / CARD_W;
		return index < this.kind.shapes().size() ? index : -1;
	}

	private enum Button {
		LOAD(10, 84), UNLOAD(98, 84), DONE(226, 76);

		private final int x;
		private final int width;

		Button(int x, int width) {
			this.x = x;
			this.width = width;
		}

		private Component label() {
			return Component.translatable("screen.arborwright." + this.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	private boolean isOn(Button button, double x, double y) {
		return isIn(x, y, this.left + button.x, this.top + BUTTON_Y, button.width, BUTTON_H);
	}

	private boolean works(Button button) {
		return button == Button.DONE || (button == Button.LOAD ? this.carried(this.kind) > 0 && loaded(this.kind) < StaffData.ROOM : loaded(this.kind) > 0);
	}

	@Override
	void paint(Canvas canvas, int mouseX, int mouseY) {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
		if (StaffItem.held(player()).isEmpty()) {
			this.onClose();
			return;
		}
		int x = this.left, y = this.top;
		panel(canvas, x, y, x + WIDTH, y + HEIGHT);
		canvas.text(this.title, x + 10, y + 10, TEXT, true);
		Component kindName = TreeKinds.name(this.kind);
		canvas.text(kindName, x + WIDTH - 10 - canvas.width(kindName), y + 10, PICKED, true);

		int kindAt = this.kindAt(mouseX, mouseY), shapeAt = this.shapeAt(mouseX, mouseY);
		well(canvas, x + KINDS_X - 2, y + KINDS_Y - 2, x + KINDS_X + COLUMNS * SLOT + 2, y + KINDS_Y + ROWS * SLOT + 2);
		for (int i = this.firstRow * COLUMNS; i < Math.min(this.kinds.size(), (this.firstRow + ROWS) * COLUMNS); i++) {
			this.paintKind(canvas, this.kinds.get(i), x + KINDS_X + i % COLUMNS * SLOT, y + KINDS_Y + (i / COLUMNS - this.firstRow) * SLOT, i == kindAt);
		}
		if (this.lastRow() > 0) {
			int track = ROWS * SLOT, size = track * ROWS / (this.lastRow() + ROWS), from = y + KINDS_Y + (track - size) * this.firstRow / this.lastRow();
			canvas.fill(x + KINDS_X + COLUMNS * SLOT + 3, from, x + KINDS_X + COLUMNS * SLOT + 5, from + size, HOVER);
		}
		for (int i = 0; i < this.kind.shapes().size(); i++) {
			this.paintShape(canvas, this.kind.shapes().get(i), x + CARDS_X + i % CARDS * CARD_W, y + CARDS_Y + i / CARDS * CARD_H, i == shapeAt);
		}
		for (Button button : Button.values()) {
			this.paintButton(canvas, button, this.isOn(button, mouseX, mouseY));
		}

		if (kindAt >= 0) {
			TreeKind hovered = this.kinds.get(kindAt);
			canvas.tooltip(Component.translatable("screen.arborwright.count", TreeKinds.name(hovered), loaded(hovered), this.carried(hovered)), mouseX, mouseY);
		} else if (shapeAt >= 0) {
			canvas.tooltip(TreeKinds.name(this.kind, this.kind.shapes().get(shapeAt)), mouseX, mouseY);
		}
	}

	private static void panel(Canvas canvas, int left, int top, int right, int bottom) {
		// A wooden sign with cut corners.
		canvas.fill(left + 2, top, right - 2, bottom, EDGE);
		canvas.fill(left, top + 2, right, bottom - 2, EDGE);
		canvas.fill(left + 1, top + 1, right - 1, bottom - 1, EDGE);
		canvas.fill(left + 2, top + 2, right - 2, bottom - 2, WOOD_LIGHT);
		canvas.fill(left + 4, top + 4, right - 2, bottom - 2, WOOD_DARK);
		canvas.fill(left + 4, top + 4, right - 4, bottom - 4, WOOD);
		for (int y = top + 22; y < bottom - 8; y += 26) {
			canvas.fill(left + 4, y, right - 4, y + 1, WOOD_DARK);
		}
	}

	private static void well(Canvas canvas, int left, int top, int right, int bottom) {
		canvas.fill(left, top, right, bottom, EDGE);
		canvas.fill(left + 1, top + 1, right, bottom, WOOD_LIGHT);
		canvas.fill(left + 1, top + 1, right - 1, bottom - 1, WELL);
	}

	private void paintKind(Canvas canvas, TreeKind kind, int x, int y, boolean hovered) {
		if (kind == this.kind) {
			canvas.fill(x, y, x + SLOT, y + SLOT, PICKED);
			canvas.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, WOOD);
		} else if (hovered) {
			canvas.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, HOVER);
		}
		canvas.item(new ItemStack(TreeKinds.sapling(kind)), x + 2, y + 2);
		int count = loaded(kind);
		if (count > 0) {
			Component text = Component.literal(Integer.toString(count));
			canvas.badge(text, x + SLOT - 1 - canvas.width(text), y + SLOT - 9, TEXT);
		}
	}

	private void paintShape(Canvas canvas, TreeShape shape, int x, int y, boolean hovered) {
		boolean picked = shape == this.shape;
		canvas.fill(x, y, x + CARD_W - 3, y + CARD_H - 3, picked ? PICKED : hovered ? TEXT_DIM : EDGE);
		canvas.fill(x + 1, y + 1, x + CARD_W - 4, y + CARD_H - 4, WOOD_DARK);
		// Sky and grass behind the tree.
		canvas.fill(x + 2, y + 2, x + 2 + PICTURE, y + 2 + PICTURE, CARD);
		canvas.fill(x + 2, y + 2 + PICTURE * 3 / 4, x + 2 + PICTURE, y + 2 + PICTURE, CARD_LOW);
		canvas.image(TreeKinds.picture(this.kind, shape), x + 2, y + 2, PICTURE, FILE);
		// The full name may be too long, and is in the tooltip too.
		Component name = TreeKinds.name(this.kind, shape);
		canvas.clip(x + 1, y + PICTURE + 3, x + CARD_W - 4, y + CARD_H - 4);
		List<Component> lines = lines(canvas, name, CARD_W - 5);
		for (int i = 0; i < lines.size(); i++) {
			Component line = lines.get(i);
			canvas.text(line, x + 1 + Math.max(0, (CARD_W - 5 - canvas.width(line)) / 2), y + PICTURE + (lines.size() == 1 ? 8 : 4 + 9 * i), picked ? PICKED : TEXT, true);
		}
		canvas.unclip();
	}

	/** Splits a long name into two lines. */
	private static List<Component> lines(Canvas canvas, Component name, int room) {
		String text = name.getString();
		if (canvas.width(name) <= room || text.indexOf(' ') < 0) {
			return List.of(name);
		}
		// As much as fits on the first line, but at least a word.
		int split = text.indexOf(' ');
		for (int next = text.indexOf(' ', split + 1); next > 0 && canvas.width(Component.literal(text.substring(0, next))) <= room; next = text.indexOf(' ', next + 1)) {
			split = next;
		}
		return List.of(Component.literal(text.substring(0, split)), Component.literal(text.substring(split + 1)));
	}

	private void paintButton(Canvas canvas, Button button, boolean hovered) {
		int x = this.left + button.x, y = this.top + BUTTON_Y;
		boolean works = this.works(button);
		canvas.fill(x, y, x + button.width, y + BUTTON_H, EDGE);
		canvas.fill(x + 1, y + 1, x + button.width - 1, y + BUTTON_H - 1, !works ? WOOD_DARK : hovered ? HOVER : WOOD_LIGHT);
		canvas.fill(x + 1, y + BUTTON_H - 3, x + button.width - 1, y + BUTTON_H - 1, WOOD_DARK);
		Component label = button.label();
		canvas.text(label, x + (button.width - canvas.width(label)) / 2, y + 3, works ? TEXT : TEXT_DIM, works);
	}

	@Override
	boolean onClick(double x, double y, int button) {
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}
		int kindAt = this.kindAt(x, y), shapeAt = this.shapeAt(x, y);
		if (kindAt >= 0) {
			if (this.kinds.get(kindAt) != this.kind) {
				this.kind = this.kinds.get(kindAt);
				this.choose(this.kind.shapes().get(0));
			}
			click();
			return true;
		}
		if (shapeAt >= 0) {
			TreeShape clicked = this.kind.shapes().get(shapeAt);
			boolean again = clicked == this.shape;
			this.choose(clicked);
			click();
			if (again) {
				this.onClose();
			}
			return true;
		}
		for (Button each : Button.values()) {
			if (this.isOn(each, x, y) && this.works(each)) {
				click();
				switch (each) {
					case LOAD -> Arborwright.toServer.accept(StaffAction.load(this.kind));
					case UNLOAD -> Arborwright.toServer.accept(StaffAction.unload(this.kind));
					case DONE -> this.onClose();
				}
				return true;
			}
		}
		return false;
	}

	private void choose(TreeShape shape) {
		this.shape = shape;
		StaffClient.choose(StaffItem.held(player()), this.kind, shape);
	}

	@Override
	boolean onScroll(double x, double y, double amount) {
		if (x >= this.left + CARDS_X) {
			return false;
		}
		this.scrollTo(this.firstRow - (int) Math.signum(amount));
		return true;
	}

	@Override
	boolean onKey(int key) {
		if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_E) {
			this.onClose();
			return true;
		}
		return false;
	}
}
