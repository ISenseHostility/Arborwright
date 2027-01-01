package io.github.isensehostility.arborwright.tree;

/**
 * What a kind of tree is made of.
 *
 * @param log    bark on the sides, rings on the ends
 * @param wood   bark on all sides
 * @param fence  for thin branches
 * @param leaves the main leaves, and then others to mix in
 */
public record Palette(String log, String wood, String fence, String... leaves) {
	static Palette of(String name) {
		return new Palette("minecraft:" + name + "_log", "minecraft:" + name + "_wood", "minecraft:" + name + "_fence", "minecraft:" + name + "_leaves");
	}

	Palette withLeaves(String... others) {
		return new Palette(this.log, this.wood, this.fence, others);
	}
}
