package io.github.isensehostility.arborwright;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Sounds of blocks worked differently before 26.3, and again since 26.4. */
final class BlockCompat {
	private BlockCompat() {
	}

	/** Sounds like leaves. */
	static BlockBehaviour.Properties leafy(BlockBehaviour.Properties properties) {
		return properties.sound(SoundType.AZALEA_LEAVES);
	}

	static Block leaves(int color, BlockBehaviour.Properties properties) {
		return new UntintedParticleLeavesBlock(0.02F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF000000 | color), AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties);
	}
}
