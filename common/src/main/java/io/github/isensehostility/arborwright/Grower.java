package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.tree.TreeKind;
import io.github.isensehostility.arborwright.tree.TreeShape;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

/** Makes saplings grow into one of our trees. */
public final class Grower {
	private Grower() {
	}

	/** Tries the shapes of this kind in a random order until one has enough room. */
	public static boolean grow(ServerLevel level, BlockPos pos, TreeKind kind, RandomSource random, boolean rareOnes, Predicate<BlockPos> allowed) {
		List<TreeShape> shapes = new ArrayList<>();
		for (TreeShape shape : kind.shapes()) {
			// The huge ones are a nice surprise, and not what you get every time.
			if (!shape.rare()) {
				shapes.add(shape);
				shapes.add(shape);
				shapes.add(shape);
			} else if (rareOnes) {
				shapes.add(shape);
			}
		}
		while (!shapes.isEmpty()) {
			TreeShape shape = shapes.get(random.nextInt(shapes.size()));
			Rotation turn = Rotation.values()[random.nextInt(4)];
			TreeSite site = TreeSite.survey(level, shape.grow(random.nextLong()), pos, turn, allowed);
			if (site.hasRoom()) {
				site.build(level);
				celebrate(level, site, random);
				return true;
			}
			shapes.removeIf(other -> other == shape);
		}
		return false;
	}

	/** Sparkles all over the new tree. */
	public static void celebrate(ServerLevel level, TreeSite site, RandomSource random) {
		List<TreeSite.Spot> spots = site.spots();
		for (int i = 0; i < 90; i++) {
			BlockPos pos = spots.get(random.nextInt(spots.size())).pos();
			level.sendParticles(i % 3 == 0 ? ParticleTypes.COMPOSTER : ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.7, 0.7, 0.7, 0.02);
		}
		BlockPos base = site.base();
		level.playSound(null, base, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1.5F, 0.8F);
		level.playSound(null, base, Arborwright.rustle(), SoundSource.BLOCKS, 2.5F, 0.6F);
		level.playSound(null, base, Compat.sound("minecraft:block.wood.place"), SoundSource.BLOCKS, 2.0F, 0.5F);
	}
}
