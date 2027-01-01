package io.github.isensehostility.arborwright.tree;

import java.util.List;

/** A finished tree. The block at 0, 0, 0 is where the sapling was. Litter has no height of its own. */
public record TreePlan(List<Spot> spots, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	public record Spot(int x, int y, int z, Piece piece) {
	}

	static TreePlan of(List<Spot> spots) {
		int[] low = {0, 0, 0}, high = {0, 0, 0};
		for (Spot spot : spots) {
			int[] at = {spot.x, spot.y, spot.z};
			for (int i = 0; i < 3; i++) {
				low[i] = Math.min(low[i], at[i]);
				high[i] = Math.max(high[i], at[i]);
			}
		}
		return new TreePlan(List.copyOf(spots), low[0], low[1], low[2], high[0], high[1], high[2]);
	}
}
