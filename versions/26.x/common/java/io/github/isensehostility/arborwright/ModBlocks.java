package io.github.isensehostility.arborwright;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

final class ModBlocks {
	private ModBlocks() {
	}

	/** Everything that is normal for blocks of this kind comes from one that is already in the game. */
	private static BlockBehaviour.Properties like(Block block, String name) {
		return BlockBehaviour.Properties.ofFullCopy(block).setId(ResourceKey.create(Registries.BLOCK, Compat.id(name)));
	}

	/** Leaves that now and then drop one of this color. */
	static Block leaves(String name, int color) {
		return BlockCompat.leaves(color, BlockCompat.leafy(like(Blocks.OAK_LEAVES, name)));
	}

	static Block strands(String name) {
		return new StrandsBlock(BlockCompat.leafy(like(Blocks.WEEPING_VINES_PLANT, name)).mapColor(MapColor.PLANT).ignitedByLava());
	}

	static Block sapling(String name, String kind) {
		return new Sapling(kind, like(Blocks.OAK_SAPLING, name));
	}

	static Item item(Block block, String name) {
		return new BlockItem(block, ItemCompat.compostable(Compat.itemProperties(name).useBlockDescriptionPrefix()));
	}

	/** Grows by itself, and then into one of our trees. */
	private static final class Sapling extends SaplingBlock {
		private final String kind;

		private Sapling(String kind, Properties properties) {
			// Not used, but it has to have one.
			super(TreeGrower.OAK, properties);
			this.kind = kind;
		}

		@Override
		public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
			if (state.getValue(STAGE) == 0) {
				level.setBlock(pos, state.cycle(STAGE), 260);
			} else {
				Grower.grow(level, pos, TreeKinds.byId(this.kind), random, false, spot -> true);
			}
		}
	}
}
