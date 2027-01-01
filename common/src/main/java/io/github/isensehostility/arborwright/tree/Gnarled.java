package io.github.isensehostility.arborwright.tree;

import java.util.List;

/** A trunk that splits again and again, like an old or a dead tree. */
final class Gnarled {
	private double height = 5, radius = 1.4, spread = 0.7, shrink = 0.8, length = 5, upward = 0.35, wobble = 1;
	private int splits = 4;
	private double leafWide, leafHigh, leafShare = 1, rough = 0.35, mixed = 0.35;
	private int roots = 5;
	private double rootLength = 3.5;
	private boolean twigs = true;

	/** How high the first fork is, how thick the trunk is, and how many times it splits after that. */
	Gnarled trunk(double height, double radius, int splits) {
		this.height = height;
		this.radius = radius;
		this.splits = splits;
		return this;
	}

	/** The length of the first branches, how far they bend away from each other, and how much they try to go up. */
	Gnarled branches(double length, double spread, double upward) {
		this.length = length;
		this.spread = spread;
		this.upward = upward;
		return this;
	}

	Gnarled wobble(double wobble) {
		this.wobble = wobble;
		return this;
	}

	/** Leaves at the given share of the ends. Without them the tree is bare. */
	Gnarled leaves(double wide, double high, double share) {
		this.leafWide = wide;
		this.leafHigh = high;
		this.leafShare = share;
		this.twigs = share < 1;
		return this;
	}

	Gnarled texture(double rough, double mixed) {
		this.rough = rough;
		this.mixed = mixed;
		return this;
	}

	Gnarled roots(int count, double length) {
		this.roots = count;
		this.rootLength = length;
		return this;
	}

	void grow(TreeBuilder b) {
		double high = this.height * b.rng.vary(0.15);
		Vec top = Vec.around(b.rng.turn(), 0).times(this.wobble * b.rng.between(0.4, 1)).add(0, high, 0);
		b.limb(b.wander(Vec.ZERO, new Vec(0, high * 0.5, 0), top, this.wobble), t -> this.radius * (1 - 0.3 * t), b.wood());
		b.roots(Vec.ZERO, this.roots, this.rootLength, this.radius, Math.max(1, this.radius * 1.4), b.wood());
		this.split(b, top, Vec.UP, this.length, this.radius * 0.72, this.splits);
	}

	private void split(TreeBuilder b, Vec from, Vec way, double length, double thick, int left) {
		Rng rng = b.rng;
		int count = left == this.splits ? 3 + (rng.chance(0.4) ? 1 : 0) : 2 + (rng.chance(0.3) ? 1 : 0);
		double first = rng.turn();
		for (int i = 0; i < count; i++) {
			Vec side = Vec.around(first + (i + rng.swing(0.2)) * 2 * Math.PI / count, 0);
			Vec next = way.add(side.times(this.spread * rng.vary(0.35) * (left == this.splits ? 1.5 : 1.1))).add(0, this.upward * 0.5, 0).unit();
			double size = length * rng.vary(0.25);
			Vec to = from.add(next.times(size));
			Vec middle = from.add(way.toward(next, 0.5).unit().times(size * 0.5)).add(rng.swing(this.wobble), rng.swing(this.wobble * 0.5), rng.swing(this.wobble));
			List<Vec> line = b.wander(from, middle, to, this.wobble * 0.5);
			if (left == 1 && this.twigs && rng.chance(0.6)) {
				b.twig(line);
			} else {
				b.limb(line, t -> Math.max(0.4, thick * (1 - 0.35 * t)), b.wood());
			}
			if (left > 1) {
				this.split(b, to, next, length * this.shrink, thick * 0.68, left - 1);
			} else if (this.leafWide > 0 && rng.chance(this.leafShare)) {
				b.blob(to, this.leafWide * rng.vary(0.2), this.leafHigh * rng.vary(0.2), this.rough, this.mixed);
			}
		}
	}
}
