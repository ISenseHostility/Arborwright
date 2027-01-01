package io.github.isensehostility.arborwright.tree;

import io.github.isensehostility.arborwright.tree.Broad.Crown;
import io.github.isensehostility.arborwright.tree.Piece.Role;
import io.github.isensehostility.arborwright.tree.TreeShape.Painter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Every tree there is. */
public final class TreeCatalog {
	private static final String MOD = "arborwright:";
	private static final String STRANDS = MOD + "willow_strands";

	private static final Palette OAK = Palette.of("oak");
	private static final Palette SPRUCE = Palette.of("spruce");
	private static final Palette BIRCH = Palette.of("birch");
	private static final Palette JUNGLE = Palette.of("jungle");
	private static final Palette ACACIA = Palette.of("acacia");
	private static final Palette DARK_OAK = Palette.of("dark_oak");
	private static final Palette PALE_OAK = Palette.of("pale_oak");
	private static final Palette CHERRY = Palette.of("cherry");
	private static final Palette MANGROVE = Palette.of("mangrove");
	private static final Palette WILLOW = SPRUCE.withLeaves(MOD + "willow_leaves");
	private static final Palette RED_MAPLE = DARK_OAK.withLeaves(MOD + "red_maple_leaves", MOD + "orange_maple_leaves");
	private static final Palette ORANGE_MAPLE = DARK_OAK.withLeaves(MOD + "orange_maple_leaves", MOD + "golden_maple_leaves");
	private static final Palette GOLDEN_MAPLE = DARK_OAK.withLeaves(MOD + "golden_maple_leaves", MOD + "orange_maple_leaves");

	/** In the order they show up in the staff. */
	public static final List<TreeKind> KINDS = List.of(
		oak(), spruce(), birch(), jungle(), acacia(), darkOak(), paleOak(), cherry(), mangrove(), poplar(), willow(), maple(),
		azalea("azalea", OAK.withLeaves("minecraft:azalea_leaves", "minecraft:flowering_azalea_leaves"), 0.3),
		azalea("flowering_azalea", OAK.withLeaves("minecraft:flowering_azalea_leaves", "minecraft:azalea_leaves"), 0.35),
		mushroom("red"), mushroom("brown"),
		fungus("crimson", "minecraft:nether_wart_block"), fungus("warped", "minecraft:warped_wart_block"));

	private TreeCatalog() {
	}

	/** Shapes for a tree from another mod. All we know of it is what it's made of. */
	public static TreeKind forOthers(String id, String sapling, Palette palette) {
		return new Shapes(palette)
			.add("meadow", TreeCatalog::meadow)
			.add("great", true, TreeCatalog::great)
			.add("twin", TreeCatalog::twin)
			.add("windswept", TreeCatalog::windswept)
			.add("forest", TreeCatalog::forest)
			.add("ancient", true, TreeCatalog::ancient)
			.kind(id, sapling);
	}

	private static final class Shapes {
		private final Palette palette;
		private final List<TreeShape> shapes = new ArrayList<>();

		Shapes(Palette palette) {
			this.palette = palette;
		}

		Shapes add(String id, Painter painter) {
			return this.add(id, this.palette, false, painter);
		}

		Shapes add(String id, boolean rare, Painter painter) {
			return this.add(id, this.palette, rare, painter);
		}

		Shapes add(String id, Palette palette, boolean rare, Painter painter) {
			this.shapes.add(new TreeShape(id, palette, rare, painter));
			return this;
		}

		TreeKind kind(String id, String sapling) {
			return new TreeKind(id, sapling, List.copyOf(this.shapes));
		}

		TreeKind kind(String id) {
			return this.kind(id, "minecraft:" + id + "_sapling");
		}
	}

	// ---- Shapes that several kinds share ----

	private static void meadow(TreeBuilder b) {
		new Broad().trunk(7.5, 1).limbs(Crown.ROUND, 7, 0.5, 4, 0.45).twigs(2, 2.4).leaves(2.9, 2.2, 1.1).grow(b);
	}

	private static void great(TreeBuilder b) {
		new Broad().trunk(12, 1.9).limbs(Crown.WIDE, 9, 0.42, 9, 0.35).lean(1, 1.2).bow(0.1).twigs(3, 4).leaves(3.3, 2.3, 1.2).roots(6, 4).grow(b);
	}

	private static void twin(TreeBuilder b) {
		new Broad().trunk(10, 1.3).stems(2, 3.2).limbs(Crown.ROUND, 5, 0.5, 4, 0.5).twigs(2, 2.6).leaves(2.8, 2, 1.1).roots(5, 2.5).grow(b);
	}

	private static void windswept(TreeBuilder b) {
		new Broad().trunk(8.5, 1.2).lean(4.5, 1).limbs(Crown.VASE, 7, 0.45, 5, 0.25).wind(0.75).twigs(2, 2.8).leaves(2.9, 1.7, 1).roots(5, 3).grow(b);
	}

	private static void forest(TreeBuilder b) {
		new Broad().trunk(18, 1.2).limbs(Crown.ROUND, 9, 0.5, 4.6, 0.6).twigs(2, 2.6).leaves(2.8, 2.2, 1.1).roots(5, 2.4).grow(b);
	}

	private static void ancient(TreeBuilder b) {
		new Gnarled().trunk(7, 2.7, 4).branches(7.5, 0.72, 0.3).leaves(3.4, 2.3, 1).roots(8, 5).grow(b);
	}

	private static void bare(TreeBuilder b) {
		new Gnarled().trunk(5.5, 1.25, 4).branches(6, 0.62, 0.45).grow(b);
	}

	// ---- The kinds ----

	private static TreeKind oak() {
		return new Shapes(OAK)
			.add("meadow", TreeCatalog::meadow)
			.add("great", true, TreeCatalog::great)
			.add("twin", TreeCatalog::twin)
			.add("windswept", TreeCatalog::windswept)
			.add("forest", TreeCatalog::forest)
			.add("ancient", true, TreeCatalog::ancient)
			.add("bare", TreeCatalog::bare)
			.kind("oak");
	}

	private static TreeKind spruce() {
		return new Shapes(SPRUCE)
			.add("fir", b -> new Conifer().trunk(19, 0.9).branches(0.12, 5.6, 1.2).layers(2.5, 1.8).grow(b))
			.add("spire", b -> new Conifer().trunk(26, 0.9).branches(0.08, 3.4, 1.3).outline(t -> Math.sqrt(1 - t)).layers(2.6, 1.6).round(0.9).grow(b))
			.add("norway", b -> new Conifer().trunk(29, 1.3).branches(0.14, 7.8, 1.3).outline(t -> StrictMath.pow(1 - t, 0.85)).layers(3, 3).roots(5, 2.5).grow(b))
			.add("pine", b -> new Broad().trunk(17, 1).lean(1.5, 1.2).limbs(Crown.WIDE, 8, 0.62, 5, 0.25).twigs(2, 2.5).leaves(2.9, 1.1, 1).grow(b))
			.add("mountain", b -> new Conifer().trunk(16, 0.9).lean(3.5, 0.35).branches(0.2, 4.6, 1.3).layers(2.4, 1.2).grow(b))
			.add("redwood", true, b -> new Conifer().trunk(46, 2.9).branches(0.34, 8, 1.5).outline(t -> Math.sqrt(1 - t)).layers(3, 2).roots(9, 4).grow(b))
			.add("bare", b -> new Conifer().trunk(17, 1).branches(0.25, 3.6, 0.8).layers(1.6, 1.2).bare().grow(b))
			.kind("spruce");
	}

	private static TreeKind birch() {
		return new Shapes(BIRCH)
			.add("slender", b -> new Broad().trunk(13, 0.6).lean(0.6, 0.6).limbs(Crown.POINTED, 9, 0.32, 3.4, 0.7).twigs(1, 1.8).leaves(1.9, 1.6, 1).roots(3, 1).grow(b))
			.add("grove", b -> new Broad().trunk(13, 1).stems(3, 3).limbs(Crown.ROUND, 5, 0.45, 2.8, 0.7).twigs(1, 1.8).leaves(2, 1.7, 1).roots(3, 1.4).grow(b))
			.add("weeping", b -> {
				new Broad().trunk(13, 0.9).limbs(Crown.ROUND, 8, 0.55, 4, 0.5).bow(0.35).twigs(2, 2.4).leaves(2.3, 1.6, 1).roots(4, 1.6).grow(b);
				b.weep(0.5, 7, 2, 2, null);
			})
			.add("leaning", b -> new Broad().trunk(12, 0.8).lean(5.5, 0.8).limbs(Crown.ROUND, 8, 0.45, 3.4, 0.6).twigs(1, 2).leaves(2.1, 1.7, 1).roots(4, 2).grow(b))
			.add("tall", b -> new Broad().trunk(22, 1).limbs(Crown.ROUND, 11, 0.45, 3.8, 0.7).twigs(2, 2).leaves(2.2, 1.9, 1).roots(4, 1.6).grow(b))
			.add("grand", true, b -> new Broad().trunk(17, 1.5).limbs(Crown.ROUND, 11, 0.38, 7, 0.55).bow(0.12).twigs(3, 3).leaves(2.6, 2, 1.2).roots(6, 3).grow(b))
			.add("bare", b -> new Gnarled().trunk(7, 0.8, 4).branches(5.6, 0.45, 0.65).wobble(0.6).roots(4, 1.5).grow(b))
			.kind("birch");
	}

	private static TreeKind jungle() {
		return new Shapes(JUNGLE)
			.add("canopy", b -> {
				new Broad().trunk(17, 1.3).limbs(Crown.VASE, 8, 0.65, 6, 0.4).twigs(2, 3).leaves(3.1, 1.6, 1.1).roots(6, 3).grow(b);
				b.vines(0.05, 9, Role.LEAVES);
				b.vines(0.08, 5, Role.WOOD);
			})
			.add("kapok", true, b -> {
				new Broad().trunk(33, 2.6).limbs(Crown.VASE, 10, 0.72, 11, 0.32).bow(0.08).twigs(3, 4.5).leaves(3.9, 1.9, 1.2).roots(8, 7).grow(b);
				b.vines(0.03, 14, Role.LEAVES);
				b.vines(0.05, 8, Role.WOOD);
			})
			.add("strangler", b -> {
				new Gnarled().trunk(9, 2.1, 3).branches(6.5, 0.9, 0.2).leaves(3.4, 1.9, 1).wobble(1.6).roots(9, 5).grow(b);
				b.vines(0.07, 12, Role.LEAVES);
				b.vines(0.12, 7, Role.WOOD);
			})
			.add("palm", b -> Exotic.palm(b, 13, 2.5, 7, 7.5))
			.add("beach_palm", b -> Exotic.palm(b, 11, 7.5, 7, 7.5))
			.add("tiered", b -> new Broad().trunk(20, 1).limbs(Crown.ROUND, 12, 0.3, 5, 0.1).twigs(2, 2.6).leaves(2.9, 1, 1).roots(5, 3).grow(b))
			.kind("jungle");
	}

	private static TreeKind acacia() {
		return new Shapes(ACACIA)
			.add("umbrella", b -> new Broad().trunk(8, 0.9).lean(1.5, 1).limbs(Crown.VASE, 7, 0.55, 6, 0.55).bow(-0.1).twigs(2, 3).leaves(3.4, 0.95, 1.1).grow(b))
			.add("terraced", b -> new Broad().trunk(13, 1).lean(2, 1.4).limbs(Crown.WIDE, 7, 0.4, 6.5, 0.2).twigs(2, 3).leaves(3.2, 0.9, 1).grow(b))
			.add("forked", b -> new Broad().trunk(9, 1.1).stems(3, 6).limbs(Crown.VASE, 3, 0.75, 3, 0.4).twigs(1, 2).leaves(3.3, 0.95, 1.1).grow(b))
			.add("windswept", b -> new Broad().trunk(8, 0.9).lean(5, 1).limbs(Crown.VASE, 6, 0.5, 5, 0.3).wind(0.8).twigs(2, 3).leaves(3.1, 0.9, 1).grow(b))
			.add("baobab", true, b -> new Broad().trunk(13, 3.3).lean(0.5, 0.4).limbs(Crown.VASE, 10, 0.82, 6, 0.55).twigs(3, 3).leaves(2.3, 0.95, 0.9).roots(8, 3).grow(b))
			.add("grand", true, b -> new Broad().trunk(13, 1.6).lean(2, 1.6).limbs(Crown.WIDE, 9, 0.5, 11, 0.4).bow(-0.05).twigs(3, 4.5).leaves(4, 1.1, 1.2).roots(6, 3.5).grow(b))
			.add("bare", b -> new Gnarled().trunk(5, 1, 4).branches(5.6, 0.85, 0.3).roots(5, 2.5).grow(b))
			.kind("acacia");
	}

	private static TreeKind darkOak() {
		return new Shapes(DARK_OAK)
			.add("gloomy", b -> new Broad().trunk(8, 1.6).limbs(Crown.VASE, 7, 0.5, 5.5, 0.35).lean(1, 1.4).twigs(2, 3).leaves(3.3, 1.8, 1.2).roots(7, 3.5).grow(b))
			.add("sprawling", b -> new Broad().trunk(7.5, 1.9).limbs(Crown.WIDE, 8, 0.4, 9, 0.22).bow(0.12).lean(1.5, 1.8).twigs(3, 3.5).leaves(3, 1.6, 1.1).roots(8, 4).grow(b))
			.add("crooked", b -> new Gnarled().trunk(5, 1.7, 3).branches(5.5, 0.85, 0.2).wobble(1.9).leaves(3.1, 2, 1).roots(6, 4).grow(b))
			.add("towering", b -> new Broad().trunk(21, 1.9).limbs(Crown.ROUND, 10, 0.52, 6, 0.5).lean(1, 1.2).twigs(2, 3.2).leaves(3.2, 2.1, 1.2).roots(7, 4).grow(b))
			.add("elder", true, b -> new Gnarled().trunk(8, 3.3, 4).branches(8.5, 0.8, 0.22).wobble(1.6).leaves(3.6, 2.2, 1).roots(9, 6).grow(b))
			.add("haunted", b -> new Gnarled().trunk(6, 1.8, 5).branches(6.5, 0.78, 0.22).wobble(1.7).roots(8, 4.5).grow(b))
			.kind("dark_oak");
	}

	private static void paleMoss(TreeBuilder b, double share, int longest) {
		b.dangle(share, longest, new Piece("minecraft:pale_hanging_moss", "tip=false", Role.HANGING), new Piece("minecraft:pale_hanging_moss", "tip=true", Role.HANGING));
		b.litter(7, 0.5, new Piece("minecraft:pale_moss_carpet", "bottom=true", Role.LITTER));
	}

	private static TreeKind paleOak() {
		return new Shapes(PALE_OAK)
			.add("ghostly", b -> {
				new Broad().trunk(9, 1.5).limbs(Crown.VASE, 7, 0.5, 5.5, 0.4).lean(1, 1.3).twigs(2, 3).leaves(3.1, 1.8, 1.1).roots(6, 3).grow(b);
				paleMoss(b, 0.22, 5);
			})
			.add("shrouded", b -> {
				new Broad().trunk(11, 1.5).limbs(Crown.ROUND, 8, 0.5, 6, 0.35).bow(0.25).twigs(3, 3).leaves(2.9, 1.7, 1.2).roots(6, 3).grow(b);
				paleMoss(b, 0.5, 9);
			})
			.add("crooked", b -> {
				new Gnarled().trunk(6, 1.6, 3).branches(5.5, 0.85, 0.25).wobble(1.9).leaves(3, 1.9, 1).roots(6, 4).grow(b);
				paleMoss(b, 0.25, 5);
			})
			.add("towering", b -> {
				new Broad().trunk(21, 1.7).limbs(Crown.ROUND, 10, 0.52, 5.5, 0.5).lean(1, 1.2).twigs(2, 3).leaves(3, 2, 1.2).roots(6, 4).grow(b);
				paleMoss(b, 0.2, 7);
			})
			.add("elder", true, b -> {
				new Gnarled().trunk(8, 3.1, 4).branches(8.5, 0.8, 0.24).wobble(1.5).leaves(3.4, 2.1, 1).roots(9, 6).grow(b);
				paleMoss(b, 0.25, 8);
			})
			.add("bare", b -> new Gnarled().trunk(6, 1.5, 5).branches(6, 0.75, 0.3).wobble(1.5).roots(7, 4).grow(b))
			.kind("pale_oak");
	}

	private static Piece[] petals() {
		List<Piece> petals = new ArrayList<>();
		for (String facing : new String[]{"north", "east", "south", "west"}) {
			for (int amount = 1; amount <= 4; amount++) {
				petals.add(new Piece("minecraft:pink_petals", "facing=" + facing + ",flower_amount=" + amount, Role.LITTER));
			}
		}
		return petals.toArray(Piece[]::new);
	}

	private static Piece[] fallenLeaves() {
		List<Piece> leaves = new ArrayList<>();
		for (String facing : new String[]{"north", "east", "south", "west"}) {
			for (int amount = 1; amount <= 4; amount++) {
				leaves.add(new Piece("minecraft:leaf_litter", "facing=" + facing + ",segment_amount=" + amount, Role.LITTER));
			}
		}
		return leaves.toArray(Piece[]::new);
	}

	private static Painter blossoming(double wide, Consumer<TreeBuilder> painter) {
		return b -> {
			painter.accept(b);
			b.litter(wide, 0.55, petals());
		};
	}

	private static TreeKind cherry() {
		return new Shapes(CHERRY)
			.add("blossom", blossoming(8, b -> new Broad().trunk(7.5, 1).lean(1, 1).limbs(Crown.VASE, 7, 0.45, 5.2, 0.5).bow(0.12).twigs(2, 2.8).leaves(3, 2, 1.1).grow(b)))
			.add("weeping", blossoming(9, b -> {
				new Broad().trunk(11, 1.2).limbs(Crown.ROUND, 9, 0.55, 5.5, 0.35).bow(0.45).twigs(3, 2.8).leaves(2.5, 1.7, 1.2).roots(5, 2.5).grow(b);
				b.weep(0.55, 9, 2.5, 2, null);
			}))
			.add("bonsai", blossoming(6, b -> new Broad().trunk(8, 1.2).lean(3, 2.6).limbs(Crown.WIDE, 5, 0.4, 5, 0.12).twigs(1, 2).leaves(2.9, 1.15, 0.9).roots(6, 2.6).grow(b)))
			.add("arching", blossoming(8, b -> new Broad().trunk(8, 1).lean(6, 0.8).limbs(Crown.VASE, 7, 0.45, 5, 0.3).bow(0.3).wind(0.45).twigs(2, 2.8).leaves(2.8, 1.8, 1).roots(5, 3).grow(b)))
			.add("twin", blossoming(9, b -> new Broad().trunk(10, 1.4).stems(2, 4.5).limbs(Crown.ROUND, 5, 0.5, 4.2, 0.45).bow(0.15).twigs(2, 2.6).leaves(2.9, 1.9, 1.1).roots(5, 2.5).grow(b)))
			.add("grand", true, blossoming(14, b -> new Broad().trunk(13, 2).lean(1.5, 1.6).limbs(Crown.WIDE, 10, 0.4, 10, 0.38).bow(0.15).twigs(3, 4).leaves(3.5, 2.3, 1.2).roots(7, 4.5).grow(b)))
			.kind("cherry");
	}

	private static void onStilts(TreeBuilder b, double high, int legs, double wide, double trunk, Broad tree) {
		Exotic.stilts(b, high, legs, wide, trunk);
		tree.roots(0, 0).grow(b);
		Piece bud = new Piece("minecraft:mangrove_propagule", "age=4,hanging=true", Role.HANGING);
		b.dangle(0.07, 1, bud, bud);
	}

	private static TreeKind mangrove() {
		return new Shapes(MANGROVE)
			.add("stilted", b -> onStilts(b, 4, 8, 4, 1, new Broad().trunk(12, 1).limbs(Crown.ROUND, 7, 0.55, 4.5, 0.45).twigs(2, 2.6).leaves(2.9, 1.9, 1.1)))
			.add("tall", b -> onStilts(b, 7, 10, 5, 1.2, new Broad().trunk(21, 1.1).limbs(Crown.ROUND, 9, 0.6, 4.6, 0.5).twigs(2, 2.6).leaves(2.9, 1.9, 1.1)))
			.add("spreading", b -> {
				onStilts(b, 4, 11, 6.5, 1.4, new Broad().trunk(11, 1.4).limbs(Crown.WIDE, 9, 0.55, 8, 0.25).bow(0.1).twigs(3, 3.2).leaves(3, 1.6, 1.2));
				b.vines(0.05, 6, Role.LEAVES);
			})
			.add("leaning", b -> onStilts(b, 4.5, 8, 4.5, 1, new Broad().trunk(13, 1).lean(6, 1).limbs(Crown.ROUND, 7, 0.55, 4.5, 0.4).wind(0.3).twigs(2, 2.6).leaves(2.8, 1.8, 1)))
			.add("mossy", b -> {
				onStilts(b, 5, 10, 5, 1.3, new Broad().trunk(14, 1.3).limbs(Crown.ROUND, 8, 0.5, 5.5, 0.35).bow(0.2).twigs(2, 3).leaves(3, 1.9, 1.1));
				b.vines(0.12, 8, Role.LEAVES);
				b.vines(0.12, 4, Role.WOOD);
			})
			.add("giant", true, b -> {
				onStilts(b, 10, 14, 9, 2.2, new Broad().trunk(28, 2).limbs(Crown.ROUND, 11, 0.58, 8, 0.4).twigs(3, 3.8).leaves(3.4, 2.1, 1.2));
				b.vines(0.05, 9, Role.LEAVES);
			})
			.kind("mangrove", "minecraft:mangrove_propagule");
	}

	private static Palette poplar(String color) {
		return new Palette("minecraft:poplar_log", "minecraft:poplar_wood", "minecraft:poplar_fence", "minecraft:" + color + "_poplar_leaves");
	}

	private static Painter column(double height, double wide) {
		return b -> {
			new Conifer().trunk(height, 0.9).branches(0.1, wide, 0.8).outline(t -> StrictMath.pow(StrictMath.sin(Math.PI * (0.2 + 0.8 * t)), 0.6)).layers(1.9, -0.8).round(1.6).texture(0.35, 0).grow(b);
			b.litter(6, 0.5, fallenLeaves());
		};
	}

	private static TreeKind poplar() {
		Palette mixed = poplar("orange").withLeaves("minecraft:orange_poplar_leaves", "minecraft:yellow_poplar_leaves", "minecraft:red_poplar_leaves");
		return new Shapes(mixed)
			.add("golden_column", poplar("yellow"), false, column(21, 3))
			.add("amber_column", poplar("orange"), false, column(24, 3.2))
			.add("crimson_column", poplar("red"), false, column(20, 3))
			.add("bonfire", b -> {
				new Broad().trunk(13, 1.1).limbs(Crown.POINTED, 10, 0.3, 5, 0.9).twigs(2, 2.5).leaves(2.6, 2.3, 1).texture(0.35, 0.5).grow(b);
				b.litter(9, 0.5, fallenLeaves());
			})
			.add("twin", b -> {
				new Broad().trunk(15, 1.3).stems(2, 3).limbs(Crown.ROUND, 7, 0.35, 3, 0.9).twigs(1, 2).leaves(2.3, 2.3, 1).texture(0.35, 0.4).grow(b);
				b.litter(8, 0.5, fallenLeaves());
			})
			.add("monarch", true, b -> {
				new Broad().trunk(27, 1.9).limbs(Crown.POINTED, 16, 0.28, 8, 0.8).twigs(3, 3).leaves(2.9, 2.5, 1.1).texture(0.35, 0.45).roots(7, 3.5).grow(b);
				b.litter(13, 0.5, fallenLeaves());
			})
			.kind("poplar");
	}

	private static TreeKind willow() {
		return new Shapes(WILLOW)
			.add("weeping", b -> {
				new Broad().trunk(12, 1.5).lean(1, 1.2).limbs(Crown.WIDE, 9, 0.48, 7, 0.45).bow(0.4).twigs(3, 3).leaves(2.8, 2.5, 1.25).roots(7, 3).grow(b);
				b.weep(0.5, 12, 3, 1, STRANDS);
			})
			.add("young", b -> {
				new Broad().trunk(7.5, 0.9).limbs(Crown.WIDE, 7, 0.5, 4.2, 0.5).bow(0.4).twigs(2, 2).leaves(2.2, 2, 1.2).roots(4, 1.8).grow(b);
				b.weep(0.5, 8, 2, 1, STRANDS);
			})
			.add("riverside", b -> {
				new Broad().trunk(11, 1.4).lean(6, 1.3).limbs(Crown.WIDE, 8, 0.48, 6.5, 0.4).bow(0.4).wind(0.4).twigs(3, 2.8).leaves(2.8, 2, 1.1).roots(7, 3.5).grow(b);
				b.weep(0.5, 12, 3, 1, STRANDS);
			})
			.add("curtain", b -> {
				new Broad().trunk(15, 1.6).limbs(Crown.WIDE, 11, 0.55, 8, 0.4).bow(0.35).twigs(3, 3).leaves(2.8, 1.8, 1.3).roots(7, 3).grow(b);
				b.weep(0.68, 18, 4.5, 1, STRANDS);
			})
			.add("old", true, b -> {
				new Gnarled().trunk(6, 2.6, 4).branches(7.5, 0.75, 0.28).wobble(1.4).leaves(3.5, 2.5, 1).roots(9, 5).grow(b);
				b.weep(0.52, 16, 4, 1, STRANDS);
			})
			.add("bare", b -> new Gnarled().trunk(5, 2, 5).branches(6.8, 0.72, 0.28).wobble(1.6).roots(8, 4.5).grow(b))
			.kind("willow", MOD + "willow_sapling");
	}

	private static Painter autumn(double wide, Consumer<TreeBuilder> painter) {
		return b -> {
			painter.accept(b);
			b.litter(wide, 0.55, fallenLeaves());
		};
	}

	private static TreeKind maple() {
		return new Shapes(RED_MAPLE)
			.add("scarlet", autumn(8, b -> new Broad().trunk(9, 1.1).limbs(Crown.ROUND, 8, 0.42, 4.6, 0.55).twigs(2, 2.6).leaves(2.8, 2.1, 1.1).texture(0.35, 0.3).grow(b)))
			.add("amber", ORANGE_MAPLE, false, autumn(8, b -> new Broad().trunk(11, 1.1).lean(1, 1).limbs(Crown.POINTED, 9, 0.35, 5.5, 0.6).twigs(2, 2.8).leaves(2.8, 2.1, 1).texture(0.35, 0.35).grow(b)))
			.add("golden", GOLDEN_MAPLE, false, autumn(8, b -> new Broad().trunk(13, 1.2).limbs(Crown.ROUND, 9, 0.42, 4.8, 0.6).twigs(2, 2.6).leaves(2.8, 2.2, 1.1).texture(0.35, 0.3).grow(b)))
			.add("garden", autumn(6, b -> new Broad().trunk(6.5, 1).lean(2.5, 2).limbs(Crown.WIDE, 6, 0.4, 5, 0.18).bow(0.1).twigs(2, 2.2).leaves(2.8, 1.2, 1).texture(0.3, 0.2).roots(6, 2.4).grow(b)))
			.add("twin", ORANGE_MAPLE, false, autumn(9, b -> new Broad().trunk(12, 1.4).stems(2, 4).limbs(Crown.ROUND, 6, 0.42, 4, 0.6).twigs(2, 2.6).leaves(2.7, 2, 1.1).texture(0.35, 0.4).roots(5, 2.5).grow(b)))
			.add("monarch", true, autumn(14, b -> new Broad().trunk(16, 2).lean(1, 1.4).limbs(Crown.ROUND, 12, 0.36, 9, 0.5).bow(0.08).twigs(3, 4).leaves(3.3, 2.4, 1.2).texture(0.35, 0.4).roots(8, 4).grow(b)))
			.add("bare", autumn(7, b -> new Gnarled().trunk(6, 1.1, 4).branches(5.8, 0.6, 0.5).leaves(1.4, 1, 0.15).roots(5, 2.5).grow(b)))
			.kind("maple", MOD + "maple_sapling");
	}

	private static TreeKind azalea(String id, Palette palette, double mixed) {
		return new Shapes(palette)
			.add("garden", b -> new Broad().trunk(5, 0.8).lean(1, 1.2).limbs(Crown.ROUND, 6, 0.45, 3, 0.5).twigs(1, 2).leaves(2.6, 1.8, 1.1).texture(0.35, mixed).roots(4, 1.8).grow(b))
			.add("spreading", b -> new Broad().trunk(6.5, 1.1).lean(1, 1.5).limbs(Crown.WIDE, 7, 0.45, 6, 0.25).bow(0.12).twigs(2, 2.8).leaves(2.8, 1.5, 1.1).texture(0.35, mixed).roots(6, 3).grow(b))
			.add("bonsai", b -> new Broad().trunk(7, 1).lean(3, 2.8).limbs(Crown.WIDE, 5, 0.42, 4.5, 0.1).twigs(1, 2).leaves(2.7, 1.1, 0.9).texture(0.3, mixed).roots(6, 2.5).grow(b))
			.add("hanging", b -> {
				new Broad().trunk(10, 1.1).limbs(Crown.ROUND, 8, 0.5, 5, 0.35).bow(0.25).twigs(2, 2.8).leaves(2.8, 1.8, 1.1).texture(0.35, mixed).roots(5, 2.5).grow(b);
				b.dangle(0.2, 6, new Piece("minecraft:cave_vines_plant", "berries=false", Role.HANGING), new Piece("minecraft:cave_vines", "age=25,berries=true", Role.HANGING));
			})
			.add("twin", b -> new Broad().trunk(8, 1.2).stems(2, 3.5).limbs(Crown.ROUND, 5, 0.5, 3.6, 0.45).twigs(2, 2.2).leaves(2.6, 1.8, 1.1).texture(0.35, mixed).roots(5, 2.4).grow(b))
			.add("old", true, b -> {
				new Gnarled().trunk(6, 2.1, 4).branches(6.5, 0.75, 0.3).wobble(1.4).leaves(3.1, 2, 1).texture(0.35, mixed).roots(8, 4.5).grow(b);
				b.dangle(0.07, 7, new Piece("minecraft:cave_vines_plant", "berries=false", Role.HANGING), new Piece("minecraft:cave_vines", "age=25,berries=true", Role.HANGING));
			})
			.kind(id, "minecraft:" + id);
	}

	private static TreeKind mushroom(String color) {
		Piece cap = Exotic.mushroom(color), stalk = Exotic.stalk();
		return new Shapes(OAK)
			.add("toadstool", b -> {
				Vec top = Exotic.stem(b, Vec.ZERO, b.rng.between(7, 9), 0.8, 1, stalk);
				Exotic.cap(b, top, 5, 2, 0.05, d -> 3.2 * Math.sqrt(1 - d * d) - 0.5, cap);
			})
			.add("parasol", b -> {
				Vec top = Exotic.stem(b, Vec.ZERO, b.rng.between(10, 13), 1.5, 0.9, stalk);
				Exotic.cap(b, top, 7, 1, 0.1, d -> 1.6 * (1 - d * d) + (d < 0.16 ? 1 : 0), cap);
			})
			.add("bell", b -> {
				Vec top = Exotic.stem(b, Vec.ZERO, b.rng.between(9, 12), 1, 0.9, stalk);
				Exotic.cap(b, top, 3.9, 1, 0.1, d -> 2 - 7 * StrictMath.pow(d, 2.2), cap);
			})
			.add("family", b -> {
				double turn = b.rng.turn();
				double[][] sizes = {{10, 4.6, 0.9}, {6.5, 3.4, 0.7}, {4, 2.5, 0.4}, {2.6, 1.7, 0.4}};
				for (int i = 0; i < sizes.length; i++) {
					double high = sizes[i][0] * b.rng.vary(0.12), wide = sizes[i][1];
					Vec from = i == 0 ? Vec.ZERO : Vec.around(turn + i * 2.1, 0).times(sizes[0][1] * 0.75 + wide);
					Vec top = Exotic.stem(b, from, high, i == 0 ? 0.5 : 1, sizes[i][2], stalk);
					Exotic.cap(b, top, wide, 1, 0.05, d -> wide * 0.6 * Math.sqrt(1 - d * d), cap);
				}
			})
			.add("leaning", b -> {
				Vec top = Exotic.stem(b, Vec.ZERO, b.rng.between(9, 11), 5.5, 1, stalk);
				Exotic.cap(b, top, 5.2, 1, 0.12, d -> 2.6 * (1 - d * d), cap);
			})
			.add("tiered", b -> {
				double high = b.rng.between(15, 18);
				Vec top = Exotic.stem(b, Vec.ZERO, high, 1, 1, stalk);
				for (int i = 0; i < 3; i++) {
					double wide = 5.4 - i * 1.3;
					Exotic.cap(b, Vec.ZERO.toward(top, 0.5 + i * 0.25), wide, 1, 0.1, d -> 1.9 * (1 - d * d), cap);
				}
			})
			.add("giant", true, b -> {
				Vec top = Exotic.stem(b, Vec.ZERO, b.rng.between(20, 24), 2, 2, stalk);
				Exotic.cap(b, top, 10.5, 3, 0.06, d -> 6 * Math.sqrt(1 - d * d) - 1, cap);
				b.sprinkle(0.02, Role.CAP, new Piece("minecraft:shroomlight", "", Role.ACCENT));
			})
			.kind(color + "_mushroom", "minecraft:" + color + "_mushroom");
	}

	private static TreeKind fungus(String name, String wart) {
		Palette palette = new Palette("minecraft:" + name + "_stem", "minecraft:" + name + "_hyphae", "minecraft:" + name + "_fence", wart);
		Piece light = new Piece("minecraft:shroomlight", "", Role.ACCENT), cap = new Piece(wart, "", Role.LEAVES);
		Consumer<TreeBuilder> finish = b -> {
			b.sprinkle(0.045, Role.LEAVES, light);
			b.dangle(0.12, 6, new Piece("minecraft:weeping_vines_plant", "", Role.HANGING), new Piece("minecraft:weeping_vines", "age=25", Role.HANGING));
		};
		return new Shapes(palette)
			.add("umbrella", b -> {
				Vec top = new Vec(0, b.rng.between(10, 13), 0);
				b.limb(b.wander(Vec.ZERO, top.times(0.5), top, 0.8), t -> 1 - 0.4 * t, b.wood());
				b.roots(Vec.ZERO, 5, 2.4, 1, 1.5, b.wood());
				Exotic.cap(b, top, 6.5, 2, 0.18, d -> 3 * (1 - d * d), cap);
				finish.accept(b);
			})
			.add("tiered", b -> {
				double high = b.rng.between(18, 21);
				Vec top = new Vec(b.rng.swing(1.5), high, b.rng.swing(1.5));
				List<Vec> trunk = b.wander(Vec.ZERO, new Vec(0, high * 0.5, 0), top, 0.8);
				b.limb(trunk, t -> 1.1 - 0.6 * t, b.wood());
				b.roots(Vec.ZERO, 5, 2.4, 1.1, 1.5, b.wood());
				for (int i = 0; i < 3; i++) {
					Exotic.cap(b, TreeBuilder.along(trunk, 0.42 + i * 0.29), 6.2 - i * 1.3, 1, 0.2, d -> 2.2 * (1 - d * d), cap);
				}
				finish.accept(b);
			})
			.add("branching", b -> {
				new Broad().trunk(11, 1.1).lean(1, 1.2).limbs(Crown.VASE, 6, 0.45, 5.5, 0.6).bow(-0.15).twigs(0, 0).leaves(3.2, 1.5, 1.3).roots(5, 2.5).grow(b);
				finish.accept(b);
			})
			.add("twisted", b -> {
				new Gnarled().trunk(6, 1.5, 3).branches(6, 0.85, 0.3).wobble(2.2).leaves(2.9, 1.7, 1).roots(7, 4).grow(b);
				finish.accept(b);
			})
			.add("weeping", b -> {
				double high = b.rng.between(12, 15);
				Vec top = new Vec(0, high, 0);
				b.limb(b.wander(Vec.ZERO, top.times(0.5), top, 0.8), t -> 1.1 - 0.4 * t, b.wood());
				b.roots(Vec.ZERO, 6, 2.6, 1.1, 1.5, b.wood());
				Exotic.cap(b, top, 5.4, 4, 0.25, d -> 3.6 * (1 - StrictMath.pow(d, 3)), cap);
				b.sprinkle(0.05, Role.LEAVES, light);
				b.dangle(0.5, 9, new Piece("minecraft:weeping_vines_plant", "", Role.HANGING), new Piece("minecraft:weeping_vines", "age=25", Role.HANGING));
			})
			.add("colossal", true, b -> {
				double high = b.rng.between(27, 32);
				Vec top = new Vec(b.rng.swing(2), high, b.rng.swing(2));
				List<Vec> trunk = b.wander(Vec.ZERO, new Vec(0, high * 0.5, 0), top, 1.6);
				b.limb(trunk, t -> 2.5 - 1.3 * t, b.wood());
				b.roots(Vec.ZERO, 9, 5, 2.5, 3.5, b.wood());
				for (int i = 0; i < 4; i++) {
					Vec from = TreeBuilder.along(trunk, 0.4 + i * 0.1), to = from.add(Vec.around(i * 1.8 + b.rng.swing(0.4), 0.55).times(7.5));
					b.limb(b.wander(from, from.toward(to, 0.5).add(0, -1, 0), to, 0.5), t -> 0.9 - 0.4 * t, b.wood());
					Exotic.cap(b, to, 4.2, 1, 0.2, d -> 2 * (1 - d * d), cap);
				}
				Exotic.cap(b, top, 10, 3, 0.16, d -> 5 * (1 - d * d), cap);
				finish.accept(b);
			})
			.kind(name + "_fungus", "minecraft:" + name + "_fungus");
	}
}
