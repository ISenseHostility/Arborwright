package io.github.isensehostility.arborwright;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

/** What the shared code needs from Minecraft, but is written differently in other versions. */
public final class Compat {
	private Compat() {
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(Arborwright.MOD_ID, path);
	}

	/** Or null if the game doesn't have it. */
	public static Item item(String id) {
		return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null);
	}

	/** Or null if the game doesn't have it. */
	public static Block block(String id) {
		return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(null);
	}

	public static SoundEvent sound(String id) {
		return BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.parse(id)).orElseThrow();
	}

	public static Iterable<String> itemNames() {
		return BuiltInRegistries.ITEM.keySet().stream().map(ResourceLocation::toString)::iterator;
	}

	public static Item.Properties itemProperties(String name) {
		return new Item.Properties();
	}

	/** Empty if there is nothing. */
	public static String readText(ItemStack stack, String key) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? "" : data.copyTag().getString(key);
	}

	public static void writeText(ItemStack stack, String key, String text) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			if (text.isEmpty()) {
				tag.remove(key);
			} else {
				tag.putString(key, text);
			}
		});
	}

	/** Shows a line above the hotbar. */
	public static void overlay(Player player, Component text) {
		player.displayClientMessage(text, true);
	}

	public static void give(ServerPlayer player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack);
	}

	public static void award(Player player, String advancement) {
		if (player instanceof ServerPlayer serverPlayer && serverPlayer.getServer() != null) {
			AdvancementHolder holder = serverPlayer.getServer().getAdvancements().get(id(advancement));
			if (holder != null) {
				serverPlayer.getAdvancements().award(holder, "done");
			}
		}
	}
}
