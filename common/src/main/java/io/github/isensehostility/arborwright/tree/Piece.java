package io.github.isensehostility.arborwright.tree;

/**
 * One block of a tree: its name, its properties as in a command ("axis=y,lit=true", or empty), and what it is for.
 */
public record Piece(String block, String properties, Role role) {
	/** Where two things want the same spot, the later one in this list wins. */
	public enum Role {
		/** Lies on the ground around the tree, wherever that is. */
		LITTER,
		/** Hangs below a leaf, a cap or a branch. */
		HANGING,
		LEAVES,
		/** A thin branch. Connects to what is next to it. */
		TWIG,
		/** A mushroom's cap, which has a different inside. */
		CAP,
		/** Lights and the like, that take the place of a leaf or a piece of cap. */
		ACCENT,
		/** Goes into the ground if there is a gap to fill. Nobody misses it otherwise. */
		FOOTING,
		WOOD
	}

	Piece with(String more) {
		return new Piece(this.block, this.properties.isEmpty() ? more : this.properties + "," + more, this.role);
	}

	Piece as(Role other) {
		return new Piece(this.block, this.properties, other);
	}

	@Override
	public String toString() {
		return this.properties.isEmpty() ? this.block : this.block + "[" + this.properties + "]";
	}
}
