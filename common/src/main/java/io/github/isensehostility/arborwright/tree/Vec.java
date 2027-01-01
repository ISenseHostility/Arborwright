package io.github.isensehostility.arborwright.tree;

/** A point or a direction. Trigonometry goes through StrictMath, so every computer grows exactly the same tree. */
record Vec(double x, double y, double z) {
	static final Vec ZERO = new Vec(0, 0, 0);
	static final Vec UP = new Vec(0, 1, 0);

	/** A direction from an angle around the trunk and a slope: 0 is level, 1 is 45 degrees up. Always one long sideways. */
	static Vec around(double angle, double slope) {
		return new Vec(StrictMath.cos(angle), slope, StrictMath.sin(angle));
	}

	Vec add(Vec other) {
		return new Vec(this.x + other.x, this.y + other.y, this.z + other.z);
	}

	Vec add(double dx, double dy, double dz) {
		return new Vec(this.x + dx, this.y + dy, this.z + dz);
	}

	Vec minus(Vec other) {
		return new Vec(this.x - other.x, this.y - other.y, this.z - other.z);
	}

	Vec times(double factor) {
		return new Vec(this.x * factor, this.y * factor, this.z * factor);
	}

	double length() {
		return StrictMath.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
	}

	Vec unit() {
		double length = this.length();
		return length < 1.0E-6 ? UP : this.times(1 / length);
	}

	Vec toward(Vec other, double t) {
		return new Vec(this.x + (other.x - this.x) * t, this.y + (other.y - this.y) * t, this.z + (other.z - this.z) * t);
	}

	/** The angle around the trunk. */
	double angle() {
		return StrictMath.atan2(this.z, this.x);
	}
}
