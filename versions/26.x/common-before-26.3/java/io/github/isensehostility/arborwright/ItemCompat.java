package io.github.isensehostility.arborwright;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.ComposterBlock;

/** Since 26.3, these things work differently. */
final class ItemCompat {
	private ItemCompat() {
	}

	static void give(ServerPlayer player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack);
	}

	static Item.Properties compostable(Item.Properties properties) {
		return properties;
	}

	/** The composter has its own list. */
	static void addToComposter(ItemLike item) {
		ComposterBlock.COMPOSTABLES.put(item, 0.3F);
	}
}
