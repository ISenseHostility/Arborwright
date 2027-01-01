package io.github.isensehostility.arborwright;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.OakTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

final class ModBlocks {
	private ModBlocks() {
	}

	/** Everything that is normal for blocks of this kind comes from one that is already in the game. */
	private static BlockBehaviour.Properties like(Block block) {
		return BlockBehaviour.Properties.copy(block);
	}

	/** In later versions, they now and then drop a leaf of this color. */
	static Block leaves(String name, int color) {
		return new LeavesBlock(like(Blocks.OAK_LEAVES).mapColor(MapColor.PLANT).sound(SoundType.AZALEA_LEAVES));
	}

	static Block strands(String name) {
		return new StrandsBlock(like(Blocks.WEEPING_VINES_PLANT).sound(SoundType.AZALEA_LEAVES).mapColor(MapColor.PLANT).ignitedByLava());
	}

	static Block sapling(String name, String kind) {
		return new Sapling(kind, like(Blocks.OAK_SAPLING));
	}

	static Item item(Block block, String name) {
		return new BlockItem(block, Compat.itemProperties(name));
	}

	/** Grows by itself, and then into one of our trees. */
	private static final class Sapling extends SaplingBlock {
		private final String kind;

		private Sapling(String kind, Properties properties) {
			// Not used, but it has to have one.
			super(new OakTreeGrower(), properties);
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
