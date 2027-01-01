package io.github.isensehostility.arborwright.tree;

import io.github.isensehostility.arborwright.tree.Piece.Role;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleUnaryOperator;

/** The shapes that only one or two kinds of trees have. */
final class Exotic {
	private Exotic() {
	}

	/** A bent trunk with a few long leaves on top. */
	static void palm(TreeBuilder b, double height, double lean, int fronds, double length) {
		Rng rng = b.rng;
		double high = height * rng.vary(0.15), angle = rng.turn(), size = length * rng.vary(0.1);
		Vec tip = Vec.around(angle, 0).times(lean).add(0, high, 0);
		b.limb(b.wander(Vec.ZERO, Vec.around(angle, 0).times(lean * 0.9).add(0, high * 0.35, 0), tip, 0.2), t -> t < 0.04 ? 0.75 : 0.4, b.wood());
		double first = rng.turn();
		for (int i = 0; i < fronds; i++) {
			double way = first + (i + rng.swing(0.15)) * 2 * Math.PI / fronds, rise = rng.between(0.35, 0.75);
			Vec side = Vec.around(way, 0), across = Vec.around(way + Math.PI / 2, 0);
			for (double s = 0; s <= size; s += 0.4) {
				double t = s / size;
				Vec at = tip.add(side.times(s * (1 - 0.18 * t))).add(0, 1 + size * (rise * t - 1.15 * t * t), 0);
				double half = t > 0.3 && t < 0.75 && i % 2 == 0 ? 0.6 : 0;
				for (double w = -half; w <= half + 0.01; w += 0.5) {
					Vec leaf = at.add(across.times(w)).add(0, -Math.abs(w) * 0.6, 0);
					int x = TreeBuilder.round(leaf.x()), y = TreeBuilder.round(leaf.y()), z = TreeBuilder.round(leaf.z());
					b.set(x, y, z, b.leaf(0));
				}
			}
		}
		b.blob(tip.add(0, 0.5, 0), 1.3, 1, 0, 0);
	}

	/** Stands on legs that arch out of its trunk. Returns where the trunk begins. */
	static Vec stilts(TreeBuilder b, double height, int count, double wide, double trunk) {
		Rng rng = b.rng;
		double first = rng.turn();
		Piece root = new Piece("minecraft:mangrove_roots", "", Role.WOOD);
		for (int i = 0; i < count; i++) {
			double angle = first + (i + rng.swing(0.2)) * 2 * Math.PI / count, out = wide * rng.vary(0.25);
			Vec from = new Vec(0, height * rng.between(0.85, 1.25), 0), to = Vec.around(angle, 0).times(out).add(0, -1.5, 0);
			Vec middle = Vec.around(angle + rng.swing(0.3), 0).times(out * 0.95).add(0, height * 0.95, 0);
			List<Vec> line = new ArrayList<>();
			for (int k = 0; k <= 10; k++) {
				line.add(TreeBuilder.bend(from, middle, to, k / 10.0));
			}
			boolean thin = i % 2 == 1;
			Piece wood = b.wood();
			b.limb(line, t -> thin ? 0.4 : Math.max(0.4, trunk * 0.55 * (1 - t)), thin ? root : wood);
			if (!thin) {
				// The ends of the thick legs are loose roots as well.
				b.limb(line.subList(7, 11), t -> 0.55, root);
			}
		}
		// Keeps the spot where the sapling was from ending up empty.
		b.limb(List.of(new Vec(0, -1, 0), new Vec(0, height, 0)), t -> t < 0.5 ? 0.4 : trunk * 0.7, root);
		return new Vec(0, height, 0);
	}

	/** A surface like a bell, a plate or a dome. The outline gives the height for every distance from the middle, from 0 to 1. */
	static void cap(TreeBuilder b, Vec middle, double wide, double rim, double rough, DoubleUnaryOperator outline, Piece cap) {
		double lobes = b.rng.turn();
		Set<List<Integer>> spots = new HashSet<>();
		int reach = (int) Math.ceil(wide * 1.25);
		int cx = TreeBuilder.round(middle.x()), cz = TreeBuilder.round(middle.z());
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				double dx = x - middle.x(), dz = z - middle.z();
				double angle = StrictMath.atan2(dz, dx);
				double size = wide * (1 + rough * StrictMath.sin(angle * 3 + lobes) * 0.5 + rough * StrictMath.sin(angle * 5 - lobes) * 0.3);
				double d = Math.sqrt(dx * dx + dz * dz) / size;
				if (d > 1) {
					continue;
				}
				int top = TreeBuilder.round(middle.y() + outline.applyAsDouble(d));
				// Goes down to where the next ring starts, so that steep sides have no gaps.
				int next = TreeBuilder.round(middle.y() + outline.applyAsDouble(Math.min(1, d + 1 / size)));
				int bottom = d + 1 / size > 1 ? top - TreeBuilder.round(rim) : Math.min(top, next + 1);
				for (int y = bottom; y <= top; y++) {
					spots.add(List.of(x, y, z));
				}
			}
		}
		for (List<Integer> spot : spots) {
			int x = spot.get(0), y = spot.get(1), z = spot.get(2);
			b.set(x, y, z, cap.role() == Role.CAP ? cap.with(skin(spots, x, y, z)) : cap);
		}
	}

	/** The outside of a mushroom's cap has skin. What faces the space under it has pores. */
	private static String skin(Set<List<Integer>> cap, int x, int y, int z) {
		return "down=false,up=" + !cap.contains(List.of(x, y + 1, z)) + ",north=" + outside(cap, x, y, z - 1) + ",south=" + outside(cap, x, y, z + 1)
			+ ",west=" + outside(cap, x - 1, y, z) + ",east=" + outside(cap, x + 1, y, z);
	}

	private static boolean outside(Set<List<Integer>> cap, int x, int y, int z) {
		for (int up = y; up < y + 16; up++) {
			if (cap.contains(List.of(x, up, z))) {
				return false;
			}
		}
		return true;
	}

	static Piece mushroom(String color) {
		return new Piece("minecraft:" + color + "_mushroom_block", "", Role.CAP);
	}

	static Piece stalk() {
		return new Piece("minecraft:mushroom_stem", "", Role.WOOD);
	}

	/** A mushroom's stalk, a little wider at the bottom. Returns its top. */
	static Vec stem(TreeBuilder b, Vec from, double height, double lean, double thick, Piece piece) {
		double angle = b.rng.turn();
		Vec top = from.add(Vec.around(angle, 0).times(lean)).add(0, height, 0);
		Piece plain = piece;
		List<Vec> line = new ArrayList<>();
		Vec middle = from.add(Vec.around(angle, 0).times(lean * 0.1)).add(0, height * 0.6, 0);
		for (int i = 0; i <= 12; i++) {
			line.add(TreeBuilder.bend(from, middle, top, i / 12.0));
		}
		stroke(b, line, t -> Math.max(0.4, thick * (t < 0.2 ? 1.3 - t * 1.5 : 1)), plain);
		return top;
	}

	/** Like a limb, for blocks that don't have a direction. */
	static void stroke(TreeBuilder b, List<Vec> line, DoubleUnaryOperator radius, Piece piece) {
		for (int i = 0; i <= line.size() * 5; i++) {
			double t = i / (line.size() * 5.0), r = radius.applyAsDouble(t);
			Vec at = TreeBuilder.along(line, t);
			int reach = (int) Math.ceil(r);
			int cx = TreeBuilder.round(at.x()), cy = TreeBuilder.round(at.y()), cz = TreeBuilder.round(at.z());
			for (int x = cx - reach; x <= cx + reach; x++) {
				for (int y = cy - (r > 0.6 ? 1 : 0); y <= cy + (r > 0.6 ? 1 : 0); y++) {
					for (int z = cz - reach; z <= cz + reach; z++) {
						double dx = x - at.x(), dz = z - at.z();
						if (x == cx && y == cy && z == cz || dx * dx + dz * dz + (y - at.y()) * (y - at.y()) <= r * r) {
							b.set(x, y, z, piece);
						}
					}
				}
			}
		}
	}
}
