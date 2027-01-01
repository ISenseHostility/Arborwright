package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.world.item.ItemStack;

/** What a staff remembers: the tree that was picked, and the saplings inside. */
public final class StaffData {
	/** Four stacks of each kind. */
	public static final int ROOM = 256;
	private static final String KIND = "arborwright_kind";
	private static final String SHAPE = "arborwright_shape";
	private static final String SAPLINGS = "arborwright_saplings";

	private StaffData() {
	}

	/** Or null. */
	public static TreeKind kind(ItemStack staff) {
		return TreeKinds.byId(Compat.readText(staff, KIND));
	}

	/** Or null. */
	public static TreeShape shape(ItemStack staff) {
		TreeKind kind = kind(staff);
		return kind == null ? null : kind.shape(Compat.readText(staff, SHAPE));
	}

	public static void choose(ItemStack staff, TreeKind kind, TreeShape shape) {
		Compat.writeText(staff, KIND, kind.id());
		Compat.writeText(staff, SHAPE, shape.id());
	}

	/** Saplings by the id of their kind, written like "oak=12,birch=3". */
	private static Map<String, Integer> saplings(ItemStack staff) {
		Map<String, Integer> counts = new TreeMap<>();
		for (String part : Compat.readText(staff, SAPLINGS).split(",")) {
			int split = part.indexOf('=');
			if (split > 0) {
				try {
					counts.put(part.substring(0, split), Math.max(0, Math.min(ROOM, Integer.parseInt(part.substring(split + 1)))));
				} catch (NumberFormatException e) {
					// Someone edited it by hand. Without a number there is nothing to count.
				}
			}
		}
		return counts;
	}

	public static int count(ItemStack staff, TreeKind kind) {
		return saplings(staff).getOrDefault(kind.id(), 0);
	}

	public static void setCount(ItemStack staff, TreeKind kind, int count) {
		Map<String, Integer> counts = saplings(staff);
		if (count > 0) {
			counts.put(kind.id(), count);
		} else {
			counts.remove(kind.id());
		}
		StringBuilder text = new StringBuilder();
		counts.forEach((id, number) -> text.append(text.length() == 0 ? "" : ",").append(id).append('=').append(number));
		Compat.writeText(staff, SAPLINGS, text.toString());
	}

	/** Moves as many as fit from the stack into the staff. Returns how many that were. */
	public static int load(ItemStack staff, ItemStack saplings) {
		TreeKind kind = saplings.isEmpty() ? null : TreeKinds.bySapling(saplings.getItem());
		if (kind == null) {
			return 0;
		}
		int count = count(staff, kind), moved = Math.min(ROOM - count, saplings.getCount());
		if (moved > 0) {
			setCount(staff, kind, count + moved);
			saplings.shrink(moved);
			if (shape(staff) == null) {
				choose(staff, kind, kind.shapes().get(0));
			}
		}
		return moved;
	}
}
