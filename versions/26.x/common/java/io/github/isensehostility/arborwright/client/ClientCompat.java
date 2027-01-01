package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Compat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/** What the shared code needs from the client, but is written differently in other versions. */
public final class ClientCompat {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Compat.id("keys"));

	private ClientCompat() {
	}

	static KeyMapping key(String name, int key) {
		return new KeyMapping("key.arborwright." + name, key, CATEGORY);
	}

	static boolean isScreenOpen() {
		return Screens.isOpen();
	}

	static void open(PortableScreen screen) {
		Screens.open(screen);
	}

	static TextureAtlasSprite sprite(BlockState state) {
		return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
	}

	/** The color that the biome gives to this block, or white. */
	static int tint(ClientLevel level, BlockPos pos, BlockState state) {
		BlockTintSource source = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
		return source == null ? 0xFFFFFF : source.colorInWorld(state, level, pos) & 0xFFFFFF;
	}

	static void add(ClientLevel level, Entity entity) {
		level.addEntity(entity);
	}
}
