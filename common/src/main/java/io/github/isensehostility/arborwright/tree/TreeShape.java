package io.github.isensehostility.arborwright.tree;

/**
 * One of the looks a kind of tree can have.
 *
 * @param rare turns up less often when the tree is left to grow on its own, because it's huge
 */
public record TreeShape(String id, Palette palette, boolean rare, Painter painter) {
	interface Painter {
		void paint(TreeBuilder builder);
	}

	/** The same seed always makes the same tree. */
	public TreePlan grow(long seed) {
		TreeBuilder builder = new TreeBuilder(this.palette, seed);
		this.painter.paint(builder);
		return builder.finish();
	}
}
