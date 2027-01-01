package io.github.isensehostility.arborwright.tree;

import io.github.isensehostility.arborwright.tree.Piece.Role;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

/** The brushes that every tree is painted with. */
final class TreeBuilder {
	private static final int[][] SIDES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
	private static final String[] SIDE_NAMES = {"down", "up", "north", "south", "west", "east"};
	/** Leaves further than this from a log would wither. */
	private static final int LEAF_REACH = 6;
	private static final int EDGE = 250;

	final Rng rng;
	final Palette palette;
	private final Map<Integer, Piece> blocks = new HashMap<>();
	/** Whether leaves should hide the branches. */
	private boolean crowned;

	TreeBuilder(Palette palette, long seed) {
		this.palette = palette;
		this.rng = new Rng(seed);
	}

	private static int key(int x, int y, int z) {
		return y + 256 << 20 | x + 512 << 10 | z + 512;
	}

	private static int x(int key) {
		return (key >> 10 & 1023) - 512;
	}

	private static int y(int key) {
		return (key >> 20) - 256;
	}

	private static int z(int key) {
		return (key & 1023) - 512;
	}

	Piece get(int x, int y, int z) {
		return this.blocks.get(key(x, y, z));
	}

	boolean has(int x, int y, int z, Role role) {
		Piece piece = this.get(x, y, z);
		return piece != null && piece.role() == role;
	}

	void set(int x, int y, int z, Piece piece) {
		if (Math.abs(x) > EDGE || Math.abs(z) > EDGE || Math.abs(y) > EDGE) {
			return;
		}
		Piece old = this.get(x, y, z);
		if (old == null || old.role().compareTo(piece.role()) <= 0) {
			this.blocks.put(key(x, y, z), piece);
		}
	}

	void clear(int x, int y, int z) {
		this.blocks.remove(key(x, y, z));
	}

	static int round(double value) {
		return (int) Math.floor(value + 0.5);
	}

	// ---- Wood ----

	Piece wood() {
		return new Piece(this.palette.wood(), "", Role.WOOD);
	}

	/** A bend through three points. */
	static Vec bend(Vec from, Vec middle, Vec to, double t) {
		return from.toward(middle, t).toward(middle.toward(to, t), t);
	}

	/** Paints wood along a line. The radius is given for every spot on the way, from 0 to 1. */
	void limb(List<Vec> line, DoubleUnaryOperator radius, Piece wood) {
		double total = 0;
		for (int i = 1; i < line.size(); i++) {
			total += line.get(i).minus(line.get(i - 1)).length();
		}
		double done = 0;
		int[] last = null;
		for (int i = 1; i < line.size(); i++) {
			Vec from = line.get(i - 1), to = line.get(i), step = to.minus(from);
			double length = step.length();
			String axis = Math.abs(step.y()) >= Math.max(Math.abs(step.x()), Math.abs(step.z())) ? "y" : Math.abs(step.x()) >= Math.abs(step.z()) ? "x" : "z";
			int parts = Math.max(1, (int) Math.ceil(length / 0.3));
			for (int k = i == 1 ? 0 : 1; k <= parts; k++) {
				Vec at = from.toward(to, k / (double) parts);
				double r = radius.applyAsDouble(total == 0 ? 0 : (done + length * k / parts) / total);
				last = this.ball(at, r, wood.with("axis=" + axis), last);
			}
			done += length;
		}
	}

	private int[] ball(Vec at, double r, Piece piece, int[] last) {
		int cx = round(at.x()), cy = round(at.y()), cz = round(at.z());
		this.set(cx, cy, cz, piece);
		// Blocks that only touch at a corner look broken.
		if (last != null && last[0] != cx && last[1] != cy && last[2] != cz) {
			this.set(last[0], cy, cz, piece);
		}
		if (r > 0.6) {
			int reach = (int) Math.ceil(r);
			for (int x = cx - reach; x <= cx + reach; x++) {
				for (int y = cy - reach; y <= cy + reach; y++) {
					for (int z = cz - reach; z <= cz + reach; z++) {
						double dx = x - at.x(), dy = y - at.y(), dz = z - at.z();
						if (dx * dx + dy * dy + dz * dz <= r * r) {
							this.set(x, y, z, piece);
						}
					}
				}
			}
		}
		return new int[]{cx, cy, cz};
	}

	/** A thin branch, made of fences. Each step goes one block one way, or they wouldn't connect. */
	void twig(List<Vec> line) {
		int[] last = null;
		for (int i = 0; i <= 14; i++) {
			Vec at = along(line, i / 14.0);
			int[] now = {round(at.x()), round(at.y()), round(at.z())};
			if (last == null) {
				last = now.clone();
			}
			for (int axis : new int[]{1, 0, 2}) {
				while (last[axis] != now[axis]) {
					last[axis] += Integer.signum(now[axis] - last[axis]);
					this.set(last[0], last[1], last[2], new Piece(this.palette.fence(), "", Role.TWIG));
				}
			}
		}
	}

	/** A line from one point to another that bends and wobbles. */
	List<Vec> wander(Vec from, Vec middle, Vec to, double wobble) {
		int parts = Math.max(3, (int) Math.ceil(to.minus(from).length() / 1.5));
		double ox = this.rng.between(0, 99), oz = this.rng.between(0, 99);
		List<Vec> line = new ArrayList<>();
		for (int i = 0; i <= parts; i++) {
			double t = i / (double) parts, sway = wobble * StrictMath.sin(Math.PI * Math.min(1, t * 1.3));
			line.add(bend(from, middle, to, t).add(
				this.rng.noise(ox, t * 4, 0) * sway, this.rng.noise(ox, t * 4, 50) * sway * 0.4, this.rng.noise(oz, t * 4, 90) * sway));
		}
		return line;
	}

	/** The spot on a line, from 0 to 1. */
	static Vec along(List<Vec> line, double t) {
		double at = Math.max(0, Math.min(1, t)) * (line.size() - 1);
		int i = Math.min((int) at, line.size() - 2);
		return line.get(i).toward(line.get(i + 1), at - i);
	}

	/** Roots that leave the trunk low and dive into the ground. */
	void roots(Vec base, int count, double length, double trunk, double height, Piece wood) {
		double first = this.rng.turn();
		for (int i = 0; i < count; i++) {
			double angle = first + (i + this.rng.swing(0.25)) * 2 * Math.PI / count, size = length * this.rng.vary(0.3);
			Vec out = Vec.around(angle, 0);
			Vec from = base.add(out.times(trunk * 0.6)).add(0, height * this.rng.vary(0.25), 0);
			Vec middle = base.add(out.times(trunk + size * 0.35)).add(0, 0.1, 0);
			Vec to = base.add(Vec.around(angle + this.rng.swing(0.5), 0).times(trunk + size)).add(0, -2.2, 0);
			double thick = trunk < 1.3 ? 0.45 : trunk * 0.48;
			this.limb(this.wander(from, middle, to, trunk < 1.3 ? 0.3 : 0.6), t -> thick * (1 - t) + 0.45 * t, wood);
		}
	}

	/** Goes on down, for when the ground is not level. Only fills gaps. */
	private void footing() {
		List<Integer> bottom = new ArrayList<>();
		this.blocks.forEach((key, piece) -> {
			if (y(key) == 0 && piece.role() == Role.WOOD) {
				bottom.add(key);
			}
		});
		for (int key : bottom) {
			Piece piece = this.blocks.get(key);
			for (int y = -1; y >= -4 && this.get(x(key), y, z(key)) == null; y--) {
				this.set(x(key), y, z(key), piece.as(Role.FOOTING));
			}
		}
	}

	// ---- Leaves ----

	Piece leaf(int index) {
		return new Piece(this.palette.leaves()[index % this.palette.leaves().length], "", Role.LEAVES);
	}

	/** Chooses leaves. Kinds after the first show up in patches. */
	Piece leafAt(int x, int y, int z, double mixed) {
		if (this.palette.leaves().length == 1 || mixed <= 0) {
			return this.leaf(0);
		}
		double patch = this.rng.noise(x * 0.23 + 300, y * 0.23, z * 0.23) * 0.5 + 0.5 + (this.rng.at(x, y, z) - 0.5) * 0.35;
		if (patch > mixed) {
			return this.leaf(0);
		}
		return this.leaf(1 + (int) (this.rng.at(x / 4 + 77, y / 4, z / 4) * (this.palette.leaves().length - 1)));
	}

	/** A cushion of leaves: round on top, flatter below, and a bit ragged. */
	void blob(Vec at, double wide, double high, double rough, double mixed) {
		this.crowned = true;
		int reach = (int) Math.ceil(wide * (1 + rough)) + 1, up = (int) Math.ceil(high * (1 + rough)) + 1;
		for (int x = round(at.x()) - reach; x <= round(at.x()) + reach; x++) {
			for (int z = round(at.z()) - reach; z <= round(at.z()) + reach; z++) {
				for (int y = round(at.y()) - up; y <= round(at.y()) + up; y++) {
					double dx = (x - at.x()) / wide, dz = (z - at.z()) / wide, dy = (y - at.y()) / high;
					if (dy < 0) {
						dy *= 1.7;
					}
					double d = Math.sqrt(dx * dx + dy * dy + dz * dz) + this.rng.noise(x * 0.45, y * 0.45, z * 0.45) * rough + (this.rng.at(x, y, z) - 0.5) * rough * 0.5;
					if (d < 1) {
						this.set(x, y, z, this.leafAt(x, y, z, mixed));
					}
				}
			}
		}
	}

	/** A flat, round layer. The rim bows down by the given number of blocks. */
	void pad(Vec at, double wide, double droop, double rough, double mixed) {
		int reach = (int) Math.ceil(wide * (1 + rough)) + 1;
		for (int x = round(at.x()) - reach; x <= round(at.x()) + reach; x++) {
			for (int z = round(at.z()) - reach; z <= round(at.z()) + reach; z++) {
				double dx = x - at.x(), dz = z - at.z();
				double d = Math.sqrt(dx * dx + dz * dz) / wide + this.rng.noise(x * 0.4, at.y(), z * 0.4) * rough + (this.rng.at(x, round(at.y()), z) - 0.5) * rough * 0.6;
				if (d < 1) {
					int y = round(at.y() - droop * d * d);
					this.set(x, y, z, this.leafAt(x, y, z, mixed));
				}
			}
		}
	}

	/** Hides branches that stick out of the top of the crown. */
	private void cover() {
		List<Integer> open = new ArrayList<>();
		this.blocks.forEach((key, piece) -> {
			if (piece.role() == Role.WOOD && !this.blocks.containsKey(key + (1 << 20))) {
				int around = 0;
				for (int i = 0; i < 9; i++) {
					around += this.has(x(key) + i % 3 - 1, y(key), z(key) + i / 3 - 1, Role.LEAVES) ? 1 : 0;
					around += this.has(x(key) + i % 3 - 1, y(key) + 1, z(key) + i / 3 - 1, Role.LEAVES) ? 1 : 0;
				}
				if (around >= 3) {
					open.add(key);
				}
			}
		});
		for (int key : open) {
			this.set(x(key), y(key) + 1, z(key), this.leafAt(x(key), y(key) + 1, z(key), 0));
		}
	}

	/** Lets leaves hang down from the bottom of the crown, in bunches. Ends at the ground at the latest. */
	void weep(double share, double length, double from, int lowest, String strand) {
		List<Integer> under = new ArrayList<>();
		this.blocks.forEach((key, piece) -> {
			if (piece.role() == Role.LEAVES && !this.blocks.containsKey(key - (1 << 20))) {
				under.add(key);
			}
		});
		under.sort(Comparator.naturalOrder());
		for (int key : under) {
			int x = x(key), z = z(key), top = y(key);
			double out = Math.sqrt(x * x + z * z);
			double bunch = this.rng.noise(x * 0.55 + 40, 0, z * 0.55) * 0.62 + 0.5 + (this.rng.at(x, 3, z) - 0.5) * 0.3;
			if (out < from || bunch < 1 - share) {
				continue;
			}
			double strength = Math.min(1, (bunch - 1 + share) / share);
			int size = round(length * (0.2 + 0.8 * strength) * (0.65 + 0.6 * this.rng.at(x, 9, z)));
			int solid = strand == null ? size : round(size * (0.25 + 0.35 * strength));
			for (int i = 1; i <= size && top - i >= lowest; i++) {
				if (this.get(x, top - i, z) != null) {
					break;
				}
				if (i <= solid) {
					this.set(x, top - i, z, this.leafAt(x, top - i, z, 0));
				} else {
					boolean tip = i == size || top - i == lowest || this.get(x, top - i - 1, z) != null;
					this.set(x, top - i, z, new Piece(strand, "tip=" + tip, Role.HANGING));
				}
			}
		}
	}

	/** Something that dangles below the crown here and there. The last block may differ, as with vines that grow. */
	void dangle(double share, int longest, Piece middle, Piece end) {
		this.dangle(share, longest, middle, end, Role.LEAVES);
	}

	void dangle(double share, int longest, Piece middle, Piece end, Role below) {
		List<Integer> under = new ArrayList<>();
		this.blocks.forEach((key, piece) -> {
			if (piece.role() == below && y(key) > 3 && !this.blocks.containsKey(key - (1 << 20))) {
				under.add(key);
			}
		});
		under.sort(Comparator.naturalOrder());
		for (int key : under) {
			int x = x(key), z = z(key), top = y(key);
			if (this.rng.at(x, top, z + 31) >= share) {
				continue;
			}
			int size = 1 + (int) (this.rng.at(x, top, z + 62) * longest);
			for (int i = 1; i <= size && top - i > 1; i++) {
				if (this.get(x, top - i, z) != null) {
					break;
				}
				boolean last = i == size || top - i == 2 || this.get(x, top - i - 1, z) != null;
				this.set(x, top - i, z, last ? end : middle);
			}
		}
	}

	/** Vines on the sides of the trunk and the crown, that go down from there. */
	void vines(double share, int longest, Role on) {
		List<Integer> spots = new ArrayList<>();
		this.blocks.forEach((key, piece) -> {
			if (piece.role() == on && y(key) > 2) {
				spots.add(key);
			}
		});
		spots.sort(Comparator.reverseOrder());
		for (int key : spots) {
			for (int side = 2; side < 6; side++) {
				int x = x(key) + SIDES[side][0], z = z(key) + SIDES[side][2], top = y(key);
				if (this.rng.at(x, top + side * 300, z) >= share || this.get(x, top, z) != null) {
					continue;
				}
				// The vine holds on to the side that the block is on.
				Piece vine = new Piece("minecraft:vine", SIDE_NAMES[side ^ 1] + "=true", Role.HANGING);
				int size = 1 + (int) (this.rng.at(x, top, z + side * 50) * longest);
				for (int i = 0; i < size && top - i > 0 && this.get(x, top - i, z) == null; i++) {
					this.set(x, top - i, z, vine);
				}
			}
		}
	}

	/** Swaps some of the leaves or the cap for something else, for example lights. */
	void sprinkle(double share, Role on, Piece piece) {
		this.blocks.replaceAll((key, old) -> old.role() == on && this.rng.at(x(key), y(key) + 700, z(key)) < share ? piece : old);
	}

	/** Lies around the tree, mostly close to it. */
	void litter(double wide, double share, Piece... pieces) {
		int reach = (int) Math.ceil(wide);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double d = Math.sqrt(x * x + z * z) / wide;
				double patch = this.rng.noise(x * 0.3, 500, z * 0.3) * 0.5 + 0.5;
				if (d < 1 && this.rng.at(x, 501, z) < share * (1.3 - d) * patch * 2) {
					this.set(x, -EDGE, z, pieces[(int) (this.rng.at(x, 502, z) * pieces.length)]);
				}
			}
		}
	}

	// ---- The end ----

	TreePlan finish() {
		this.footing();
		if (this.crowned) {
			this.cover();
			this.cover();
		}
		Map<Integer, Integer> distances = this.leafDistances();
		List<Integer> keys = new ArrayList<>(this.blocks.keySet());
		keys.sort(Comparator.naturalOrder());
		List<TreePlan.Spot> spots = new ArrayList<>(keys.size());
		for (int key : keys) {
			Piece piece = this.blocks.get(key);
			piece = switch (piece.role()) {
				// The far ends of the crown stay, and the rest goes when the tree is cut down, like any other tree.
				case LEAVES -> piece.block().endsWith("_leaves")
					? distances.containsKey(key) ? piece.with("distance=" + distances.get(key) + ",persistent=false") : piece.with("distance=7,persistent=true")
					: piece;
				case TWIG -> piece.with(this.connections(key));
				default -> piece;
			};
			spots.add(new TreePlan.Spot(x(key), piece.role() == Role.LITTER ? 0 : y(key), z(key), piece));
		}
		return TreePlan.of(spots);
	}

	private Map<Integer, Integer> leafDistances() {
		Map<Integer, Integer> distances = new HashMap<>();
		ArrayDeque<Integer> open = new ArrayDeque<>();
		this.blocks.forEach((key, piece) -> {
			if (piece.role() == Role.WOOD && (piece.block().endsWith("_log") || piece.block().endsWith("_wood"))) {
				open.add(key);
			}
		});
		while (!open.isEmpty()) {
			int key = open.poll(), distance = distances.getOrDefault(key, 0) + 1;
			if (distance > LEAF_REACH) {
				continue;
			}
			for (int[] side : SIDES) {
				int next = key(x(key) + side[0], y(key) + side[1], z(key) + side[2]);
				Piece piece = this.blocks.get(next);
				if (piece != null && piece.role() == Role.LEAVES && !distances.containsKey(next)) {
					distances.put(next, distance);
					open.add(next);
				}
			}
		}
		return distances;
	}

	/** A fence reaches out to wood and other fences, but not to leaves. */
	private String connections(int key) {
		StringBuilder text = new StringBuilder();
		for (int side = 2; side < 6; side++) {
			Piece next = this.get(x(key) + SIDES[side][0], y(key), z(key) + SIDES[side][2]);
			boolean joined = next != null && (next.role() == Role.WOOD || next.role() == Role.TWIG);
			text.append(side == 2 ? "" : ",").append(SIDE_NAMES[side]).append('=').append(joined);
		}
		return text.toString();
	}
}
