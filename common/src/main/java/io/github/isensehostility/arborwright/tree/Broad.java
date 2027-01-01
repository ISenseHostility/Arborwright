package io.github.isensehostility.arborwright.tree;

import java.util.List;

/**
 * A tree with a trunk, big limbs that leave it all around, smaller branches on those, and a cushion of leaves at every
 * end. Most trees are one of these with other numbers.
 */
final class Broad {
	/** How long limbs are, from the lowest (0) to the highest (1). */
	enum Crown {
		ROUND {
			@Override
			double length(double t) {
				return 0.72 + 0.28 * StrictMath.sin(Math.PI * Math.min(1, t * 0.9 + 0.1));
			}
		},
		WIDE {
			@Override
			double length(double t) {
				return 1.1 - 0.5 * t;
			}
		},
		VASE {
			@Override
			double length(double t) {
				return 0.6 + 0.45 * t;
			}
		},
		POINTED {
			@Override
			double length(double t) {
				return 1.05 - 0.85 * t;
			}
		};

		abstract double length(double t);
	}

	private double height = 10, heightSpread = 0.12, radius = 0.9, lean, leanAngle = Double.NaN, wobble = 0.7;
	private int stems = 1;
	private double stemSpread = 2;
	private Crown crown = Crown.ROUND;
	private int limbs = 6;
	private double from = 0.5, length = 5.5, rise = 0.5, bow, wind;
	private int twigs = 2;
	private double twigLength = 3;
	private double leafWide = 2.8, leafHigh = 2, rough = 0.35, mixed = 0.35, top = 1;
	private int roots = 4;
	private double rootLength = 2.2;
	private boolean bare;

	/** How high the trunk goes, and how thick it is at the bottom. */
	Broad trunk(double height, double radius) {
		this.height = height;
		this.radius = radius;
		return this;
	}

	/** How far the top is from straight above the bottom, and how much the trunk swings on the way. */
	Broad lean(double lean, double wobble) {
		this.lean = lean;
		this.wobble = wobble;
		return this;
	}

	/** Several trunks from one spot. */
	Broad stems(int stems, double spread) {
		this.stems = stems;
		this.stemSpread = spread;
		return this;
	}

	/** Limbs start at this share of the trunk's height. Rise is how much they go up for every block sideways. */
	Broad limbs(Crown crown, int count, double from, double length, double rise) {
		this.crown = crown;
		this.limbs = count;
		this.from = from;
		this.length = length;
		this.rise = rise;
		return this;
	}

	/** Above 0, limbs go up first and come down at the end. Below 0 it's the other way around. */
	Broad bow(double bow) {
		this.bow = bow;
		return this;
	}

	/** Pushes everything to one side. */
	Broad wind(double wind) {
		this.wind = wind;
		return this;
	}

	Broad twigs(int count, double length) {
		this.twigs = count;
		this.twigLength = length;
		return this;
	}

	/** The size of each cushion of leaves. Top is how much bigger the one on the trunk is. */
	Broad leaves(double wide, double high, double top) {
		this.leafWide = wide;
		this.leafHigh = high;
		this.top = top;
		return this;
	}

	/** How ragged the leaves are, and how much there is of the other kinds of leaves. */
	Broad texture(double rough, double mixed) {
		this.rough = rough;
		this.mixed = mixed;
		return this;
	}

	Broad roots(int count, double length) {
		this.roots = count;
		this.rootLength = length;
		return this;
	}

	Broad bare() {
		this.bare = true;
		return this;
	}

	void grow(TreeBuilder b) {
		double turn = Double.isNaN(this.leanAngle) ? b.rng.turn() : this.leanAngle;
		for (int i = 0; i < this.stems; i++) {
			double angle = turn + i * 2 * Math.PI / this.stems + (i == 0 ? 0 : b.rng.swing(0.5));
			this.stem(b, angle, this.stems == 1 ? this.lean : this.stemSpread * b.rng.vary(0.2), turn);
		}
		if (this.roots > 0) {
			b.roots(Vec.ZERO, this.roots, this.rootLength, this.radius, Math.max(1, this.radius * 1.3), b.wood());
		}
	}

	private void stem(TreeBuilder b, double angle, double lean, double windAngle) {
		Rng rng = b.rng;
		double high = this.height * rng.vary(this.heightSpread);
		Vec out = Vec.around(angle, 0), tip = out.times(lean).add(0, high, 0);
		List<Vec> trunk = b.wander(Vec.ZERO, out.times(lean * (this.stems > 1 ? 0.75 : 0.15)).add(0, high * 0.55, 0), tip, this.wobble);
		double thick = this.radius / Math.sqrt(this.stems);
		b.limb(trunk, t -> Math.max(0.4, thick * (1 - 0.6 * t)), b.wood());

		Vec blow = Vec.around(windAngle, 0).times(this.wind);
		double first = rng.turn();
		for (int i = 0; i < this.limbs; i++) {
			double t = this.limbs == 1 ? 0 : i / (double) (this.limbs - 1), at = this.from + (0.97 - this.from) * Math.min(1, t + rng.swing(0.06));
			double way = first + i * 2.39996 + rng.swing(0.35), size = this.length * this.crown.length(t) * rng.vary(0.18);
			Vec start = TreeBuilder.along(trunk, at);
			Vec side = Vec.around(way, 0).add(blow);
			// The lower ones stay low and the upper ones reach up, so that together they make a dome.
			double slope = this.rise * (0.45 + 1.1 * t) * rng.vary(0.25);
			Vec end = start.add(side.times(size)).add(0, size * slope, 0);
			Vec middle = start.add(side.times(size * 0.5)).add(0, size * (slope * 0.5 + this.bow), 0);
			List<Vec> limb = b.wander(start, middle, end, this.wobble * 0.7);
			double limbThick = Math.max(0.45, thick * 0.62 * (1 - 0.35 * t));
			b.limb(limb, s -> Math.max(0.4, limbThick * (1 - 0.7 * s)), b.wood());
			this.leaves(b, end, 1);
			for (int k = 0; k < this.twigs; k++) {
				double s = 0.4 + 0.45 * (k + rng.next()) / this.twigs;
				double turn = side.angle() + (k % 2 == 0 ? 1 : -1) * rng.between(0.6, 1.2);
				Vec from = TreeBuilder.along(limb, s);
				Vec to = from.add(Vec.around(turn, this.rise * 0.7 + rng.swing(0.3)).times(this.twigLength * rng.vary(0.25)));
				b.limb(b.wander(from, from.toward(to, 0.5).add(0, this.bow * this.twigLength, 0), to, 0.3), x -> 0.4, b.wood());
				this.leaves(b, to, 0.85);
			}
		}
		if (this.top > 0) {
			this.leaves(b, tip.add(0, this.leafHigh * 0.3, 0), this.top);
		}
	}

	private void leaves(TreeBuilder b, Vec at, double size) {
		if (!this.bare) {
			double vary = size * b.rng.vary(0.15);
			b.blob(at, this.leafWide * vary, this.leafHigh * vary, this.rough, this.mixed);
			// A few smaller cushions against it make it look like foliage and not like a ball.
			for (int i = 0; i < 2; i++) {
				Vec beside = at.add(Vec.around(b.rng.turn(), 0).times(this.leafWide * vary * 0.75)).add(0, this.leafHigh * b.rng.between(-0.35, 0.6), 0);
				b.blob(beside, this.leafWide * vary * 0.62, this.leafHigh * vary * 0.62, this.rough, this.mixed);
			}
		}
	}
}
