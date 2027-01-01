package io.github.isensehostility.arborwright.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Before 26.4, renderers didn't have a registry. */
final class FabricRenderers {
	private FabricRenderers() {
	}

	static <T extends Entity> void register(EntityType<T> type, EntityRendererProvider<T> renderer) {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, renderer);
	}
}
