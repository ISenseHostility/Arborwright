package io.github.isensehostility.arborwright.tree;

import java.util.List;
import java.util.function.DoubleUnaryOperator;

/** A straight trunk with layer upon layer of branches that hang down at their ends. */
final class Conifer {
	private double height = 20, radius = 0.8, lean, from = 0.12, widest = 4.5, narrowest = 1, spacing = 2.6, droop = 1.6, rough = 0.3, mixed, wind;
	private double fill = 0.75;
	private boolean star = true, bare;
	private DoubleUnaryOperator outline = t -> 1 - t;
	private int roots = 4;
	private double rootLength = 1.6;

	Conifer trunk(double height, double radius) {
		this.height = height;
		this.radius = radius;
		return this;
	}

	Conifer lean(double lean, double wind) {
		this.lean = lean;
		this.wind = wind;
		return this;
	}

	/** Where the branches start, and how long they are at the bottom and at the top. */
	Conifer branches(double from, double widest, double narrowest) {
		this.from = from;
		this.widest = widest;
		this.narrowest = narrowest;
		return this;
	}

	/** How much of the full length branches have, from the lowest (0) to the highest (1). */
	Conifer outline(DoubleUnaryOperator outline) {
		this.outline = outline;
		return this;
	}

	/** Blocks between two layers, and how far the rim hangs down. */
	Conifer layers(double spacing, double droop) {
		this.spacing = spacing;
		this.droop = droop;
		return this;
	}

	/** Round layers, and not separate branches. Fill is how thick the green around the trunk is between them. */
	Conifer round(double fill) {
		this.star = false;
		this.fill = fill;
		return this;
	}

	Conifer texture(double rough, double mixed) {
		this.rough = rough;
		this.mixed = mixed;
		return this;
	}

	Conifer roots(int count, double length) {
		this.roots = count;
		this.rootLength = length;
		return this;
	}

	/** Only the dead branches. */
	Conifer bare() {
		this.bare = true;
		return this;
	}

	void grow(TreeBuilder b) {
		Rng rng = b.rng;
		double high = this.height * rng.vary(0.12), angle = rng.turn();
		Vec out = Vec.around(angle, 0), tip = out.times(this.lean).add(0, high, 0), blow = out.times(this.wind);
		List<Vec> trunk = b.wander(Vec.ZERO, new Vec(0, high * 0.5, 0), tip, this.lean > 0 ? 0.5 : 0.15);
		b.limb(trunk, t -> Math.max(0.4, this.radius * (1 - t)), b.wood());
		if (this.roots > 0) {
			b.roots(Vec.ZERO, this.roots, this.rootLength, this.radius, Math.max(1, this.radius), b.wood());
		}
		double y = high * this.from;
		boolean big = true;
		while (y < high - 1) {
			double t = (y - high * this.from) / (high * (1 - this.from));
			double wide = this.narrowest + (this.widest - this.narrowest) * this.outline.applyAsDouble(t);
			wide *= rng.vary(0.1) * (big ? 1 : this.star ? 0.78 : 0.62);
			Vec at = TreeBuilder.along(trunk, y / high);
			if (this.bare) {
				this.deadBranches(b, at, wide);
			} else if (this.star) {
				this.whorl(b, at, wide, blow);
			} else {
				Vec middle = at.add(blow.times(wide));
				b.blob(middle.add(0, 0.6, 0), wide, this.spacing * 0.8, this.rough, this.mixed);
				b.pad(middle, wide * 1.08, this.droop * wide / this.widest, this.rough, this.mixed);
			}
			if (this.star && this.fill > 0 && !this.bare) {
				b.blob(at.add(0, this.spacing * 0.5, 0), Math.max(1.45, wide * 0.55 * this.fill), this.spacing * 0.8, 0.2, this.mixed);
			}
			y += this.spacing * rng.vary(0.15) * (0.75 + 0.25 * wide / this.widest);
			big = !big;
		}
		if (this.bare) {
			return;
		}
		for (int i = 0; i < 5; i++) {
			b.blob(tip.add(0, -i, 0), i < 1 ? 1.1 : 1.5, 1.1, 0.05, 0);
		}
		for (int i = 0; i < 3; i++) {
			b.set(TreeBuilder.round(tip.x()), TreeBuilder.round(tip.y()) + i, TreeBuilder.round(tip.z()), b.leaf(0));
		}
	}

	/** Branches all around, each with leaves that get narrower to the end. */
	private void whorl(TreeBuilder b, Vec at, double wide, Vec blow) {
		Rng rng = b.rng;
		int count = Math.max(5, (int) (wide * 1.5));
		double first = rng.turn();
		for (int i = 0; i < count; i++) {
			Vec side = Vec.around(first + (i + rng.swing(0.25)) * 2 * Math.PI / count, 0).add(blow);
			double size = wide * rng.vary(0.16);
			if (size > 3.5) {
				b.limb(List.of(at, at.add(side.times(size * 0.55)).add(0, -this.droop * 0.15, 0)), t -> 0.4, b.wood());
			}
			for (double s = 0; s <= size; s += 0.5) {
				double t = s / size, half = 0.6 + (1 - t) * wide * 0.36 * (t < 0.25 ? 0.6 + t * 1.6 : 1);
				Vec spot = at.add(side.times(s)).add(0, 0.5 - this.droop * t * t, 0);
				int reach = (int) Math.ceil(half);
				for (int x = -reach; x <= reach; x++) {
					for (int z = -reach; z <= reach; z++) {
						int bx = TreeBuilder.round(spot.x()) + x, by = TreeBuilder.round(spot.y()), bz = TreeBuilder.round(spot.z()) + z;
						double dx = bx - spot.x(), dz = bz - spot.z();
						if (Math.sqrt(dx * dx + dz * dz) + (rng.at(bx, by, bz) - 0.5) * this.rough <= half) {
							b.set(bx, by, bz, b.leafAt(bx, by, bz, this.mixed));
							if (t < 0.55 && rng.at(bx, by + 400, bz) < 0.75) {
								b.set(bx, by + 1, bz, b.leafAt(bx, by + 1, bz, this.mixed));
							}
						}
					}
				}
			}
		}
	}

	private void deadBranches(TreeBuilder b, Vec at, double wide) {
		double first = b.rng.turn();
		for (int i = 0; i < 3; i++) {
			Vec side = Vec.around(first + (i + b.rng.swing(0.3)) * 2 * Math.PI / 3, 0);
			double size = wide * b.rng.between(0.35, 1.1);
			b.twig(List.of(at, at.add(side.times(size * 0.6)), at.add(side.times(size)).add(0, -this.droop * b.rng.next(), 0)));
		}
	}
}
