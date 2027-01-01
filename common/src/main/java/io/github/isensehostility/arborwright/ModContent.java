package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.mixin.FireInvoker;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Everything the mod adds. The loaders call these when it's time to register things. */
public final class ModContent {
	private static final List<Item> BLOCK_ITEMS = new ArrayList<>();
	public static Block willowLeaves;
	public static Block willowStrands;
	public static Block redMapleLeaves;
	public static Block orangeMapleLeaves;
	public static Block goldenMapleLeaves;
	public static Block willowSapling;
	public static Block mapleSapling;
	public static Item verdantBoneMeal;
	public static StaffItem staff;
	public static EntityType<HologramEntity> hologram;

	private ModContent() {
	}

	public static void registerBlocks(BiConsumer<String, Block> registry) {
		registry.accept("willow_leaves", willowLeaves = ModBlocks.leaves("willow_leaves", 0xA9C24A));
		registry.accept("willow_strands", willowStrands = ModBlocks.strands("willow_strands"));
		registry.accept("red_maple_leaves", redMapleLeaves = ModBlocks.leaves("red_maple_leaves", 0xC8321E));
		registry.accept("orange_maple_leaves", orangeMapleLeaves = ModBlocks.leaves("orange_maple_leaves", 0xE67A1E));
		registry.accept("golden_maple_leaves", goldenMapleLeaves = ModBlocks.leaves("golden_maple_leaves", 0xF0BC30));
		registry.accept("willow_sapling", willowSapling = ModBlocks.sapling("willow_sapling", "willow"));
		registry.accept("maple_sapling", mapleSapling = ModBlocks.sapling("maple_sapling", "maple"));
	}

	public static void registerItems(BiConsumer<String, Item> registry) {
		blockItem(registry, "willow_sapling", willowSapling);
		blockItem(registry, "maple_sapling", mapleSapling);
		blockItem(registry, "willow_leaves", willowLeaves);
		blockItem(registry, "willow_strands", willowStrands);
		blockItem(registry, "red_maple_leaves", redMapleLeaves);
		blockItem(registry, "orange_maple_leaves", orangeMapleLeaves);
		blockItem(registry, "golden_maple_leaves", goldenMapleLeaves);
		registry.accept("verdant_bone_meal", verdantBoneMeal = new VerdantBoneMealItem(Compat.itemProperties("verdant_bone_meal")));
		registry.accept("staff", staff = new StaffItem(Compat.itemProperties("staff").stacksTo(1).fireResistant()));
	}

	private static void blockItem(BiConsumer<String, Item> registry, String name, Block block) {
		Item item = ModBlocks.item(block, name);
		BLOCK_ITEMS.add(item);
		registry.accept(name, item);
	}

	public static void registerEntities(BiConsumer<String, EntityType<?>> registry) {
		registry.accept("hologram", hologram = HologramEntity.type("hologram"));
	}

	/** What has to wait until everything is registered. */
	public static void finish() {
		FireInvoker fire = (FireInvoker) Blocks.FIRE;
		for (Block block : List.of(willowLeaves, redMapleLeaves, orangeMapleLeaves, goldenMapleLeaves)) {
			fire.arborwright$setFlammable(block, 30, 60);
		}
		fire.arborwright$setFlammable(willowStrands, 15, 60);
		BLOCK_ITEMS.forEach(ItemCompat::addToComposter);
	}

	/** For the creative tab with natural blocks. */
	public static List<Item> plants() {
		return BLOCK_ITEMS;
	}

	/** For the creative tab with tools. */
	public static List<Item> tools() {
		return List.of(verdantBoneMeal, staff);
	}
}
