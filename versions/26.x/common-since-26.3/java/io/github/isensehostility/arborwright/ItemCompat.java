package io.github.isensehostility.arborwright;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Before 26.3, these things worked differently. */
final class ItemCompat {
	private ItemCompat() {
	}

	static void give(ServerPlayer player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack, null);
	}

	static Item.Properties compostable(Item.Properties properties) {
		return properties.compostable(ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.withDefaultNamespace("compostable/low")));
	}

	static void addToComposter(ItemLike item) {
	}
}
