package io.github.isensehostility.arborwright;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Since 26.3, sounds of blocks work differently. */
final class BlockCompat {
	private BlockCompat() {
	}

	/** Sounds like leaves. */
	static BlockBehaviour.Properties leafy(BlockBehaviour.Properties properties) {
		return properties.sound(SoundType.AZALEA_LEAVES);
	}

	static Block leaves(int color, BlockBehaviour.Properties properties) {
		return new UntintedParticleLeavesBlock(0.02F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF000000 | color), properties);
	}
}
