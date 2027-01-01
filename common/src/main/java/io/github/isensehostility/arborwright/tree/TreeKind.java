package io.github.isensehostility.arborwright.tree;

import java.util.List;

/** A kind of tree: what it grows from, and what it can look like. */
public record TreeKind(String id, String sapling, List<TreeShape> shapes) {
	public TreeShape shape(String id) {
		for (TreeShape shape : this.shapes) {
			if (shape.id().equals(id)) {
				return shape;
			}
		}
		return null;
	}
}
