package io.github.isensehostility.arborwright;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.ComposterBlock;

final class ItemCompat {
	private ItemCompat() {
	}

	static void addToComposter(ItemLike item) {
		ComposterBlock.COMPOSTABLES.put(item, 0.3F);
	}
}
