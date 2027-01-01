package io.github.isensehostility.arborwright.tree;

/** Random numbers that only depend on the seed, and smooth noise made from them. */
final class Rng {
	private final long seed;
	private long state;

	Rng(long seed) {
		this.seed = mix(seed + 0x9E3779B97F4A7C15L);
		this.state = this.seed;
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	/** From 0 up to 1. */
	double next() {
		this.state += 0x9E3779B97F4A7C15L;
		return (mix(this.state) >>> 11) * 0x1.0p-53;
	}

	double between(double low, double high) {
		return low + (high - low) * this.next();
	}

	/** Around 1, for example 0.8 to 1.2 for a spread of 0.2. */
	double vary(double spread) {
		return this.between(1 - spread, 1 + spread);
	}

	/** Around 0. */
	double swing(double size) {
		return this.between(-size, size);
	}

	/** From low to high, both included. */
	int whole(int low, int high) {
		return low + (int) (this.next() * (high - low + 1));
	}

	boolean chance(double chance) {
		return this.next() < chance;
	}

	double turn() {
		return this.next() * 2 * Math.PI;
	}

	/** Always the same number for the same block, from 0 up to 1. */
	double at(int x, int y, int z) {
		return (mix(this.seed ^ (x * 0x1F1F1F1F1F1F1F1FL + y * 0x5851F42D4C957F2DL + z * 0x14057B7EF767814FL)) >>> 11) * 0x1.0p-53;
	}

	/** Smooth from block to block, from -1 to 1. */
	double noise(double x, double y, double z) {
		int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
		double fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0);
		double sum = 0;
		for (int i = 0; i < 8; i++) {
			int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2;
			sum += this.at(x0 + dx, y0 + dy, z0 + dz) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
		}
		return sum * 2 - 1;
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}
}
