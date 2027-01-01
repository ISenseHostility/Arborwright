package io.github.isensehostility.arborwright;

import java.util.Optional;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Before 26.4, sounds of blocks worked differently. */
final class BlockCompat {
	private BlockCompat() {
	}

	/** Sounds like leaves. */
	static BlockBehaviour.Properties leafy(BlockBehaviour.Properties properties) {
		return properties.sound(BlockSoundSets.AZALEA_LEAVES);
	}

	static Block leaves(int color, BlockBehaviour.Properties properties) {
		return new UntintedParticleLeavesBlock(0.02F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF000000 | color), Optional.empty(), properties);
	}
}
