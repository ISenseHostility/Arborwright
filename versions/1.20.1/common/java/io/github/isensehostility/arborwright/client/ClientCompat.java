package io.github.isensehostility.arborwright.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/** What the shared code needs from the client, but is written differently in other versions. */
public final class ClientCompat {
	private ClientCompat() {
	}

	static KeyMapping key(String name, int key) {
		return new KeyMapping("key.arborwright." + name, key, "key.category.arborwright.keys");
	}

	static boolean isScreenOpen() {
		return Minecraft.getInstance().screen != null;
	}

	static void open(PortableScreen screen) {
		Minecraft.getInstance().setScreen(screen);
	}

	static TextureAtlasSprite sprite(BlockState state) {
		return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
	}

	/** The color that the biome gives to this block, or white. */
	static int tint(ClientLevel level, BlockPos pos, BlockState state) {
		return Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0) & 0xFFFFFF;
	}

	static void add(ClientLevel level, Entity entity) {
		level.putNonPlayerEntity(entity.getId(), entity);
	}
}
