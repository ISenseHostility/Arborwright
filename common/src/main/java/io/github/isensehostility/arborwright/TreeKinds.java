package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.Palette;
import io.github.isensehostility.arborwright.tree.TreeCatalog;
import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The kinds of trees that this game has: ours, as far as their sapling exists in this version, and the ones from other mods. */
public final class TreeKinds {
	private static final String SAPLING = "_sapling";
	private static Map<Item, TreeKind> bySapling;
	private static Map<String, TreeKind> byId;

	private TreeKinds() {
	}

	/** Waits until somebody asks, because by then all mods have added their blocks. */
	private static void load() {
		if (bySapling != null) {
			return;
		}
		Map<Item, TreeKind> saplings = new LinkedHashMap<>();
		Map<String, TreeKind> ids = new LinkedHashMap<>();
		for (TreeKind kind : TreeCatalog.KINDS) {
			Item item = Compat.item(kind.sapling());
			if (item != null) {
				saplings.put(item, kind);
				ids.put(kind.id(), kind);
			}
		}
		List<String> others = new ArrayList<>();
		for (String name : Compat.itemNames()) {
			if (name.endsWith(SAPLING) && !name.startsWith("minecraft:") && !name.startsWith(Arborwright.MOD_ID + ":")) {
				others.add(name);
			}
		}
		others.sort(null);
		for (String name : others) {
			String wood = name.substring(0, name.length() - SAPLING.length());
			Palette palette = new Palette(wood + "_log", wood + "_wood", wood + "_fence", wood + "_leaves");
			if (Compat.block(palette.log()) != null && Compat.block(palette.leaves()[0]) != null) {
				if (Compat.block(palette.wood()) == null) {
					palette = new Palette(palette.log(), palette.log(), palette.fence(), palette.leaves());
				}
				TreeKind kind = TreeCatalog.forOthers(wood, name, palette);
				saplings.put(Compat.item(name), kind);
				ids.put(wood, kind);
			}
		}
		bySapling = saplings;
		byId = ids;
	}

	public static List<TreeKind> all() {
		load();
		return List.copyOf(byId.values());
	}

	/** Or null. */
	public static TreeKind byId(String id) {
		load();
		return byId.get(id);
	}

	/** The kind that grows from this item, or null. */
	public static TreeKind bySapling(Item item) {
		load();
		return bySapling.get(item);
	}

	public static Item sapling(TreeKind kind) {
		return Compat.item(kind.sapling());
	}

	private static boolean isOurs(TreeKind kind) {
		return kind.id().indexOf(':') < 0;
	}

	public static Component name(TreeKind kind) {
		return isOurs(kind) ? Component.translatable("tree.arborwright." + kind.id()) : new ItemStack(sapling(kind)).getHoverName();
	}

	public static Component name(TreeKind kind, TreeShape shape) {
		return Component.translatable("tree.arborwright." + (isOurs(kind) ? kind.id() : "other") + "." + shape.id());
	}

	/** The picture in the menu. Trees from other mods borrow the ones of the oak, which has the same shapes. */
	public static String picture(TreeKind kind, TreeShape shape) {
		return "textures/gui/tree/" + (isOurs(kind) ? kind.id() : "oak") + "_" + shape.id() + ".png";
	}
}
