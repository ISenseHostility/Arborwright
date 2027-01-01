package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Compat;
import io.github.isensehostility.arborwright.HologramEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Before 26.4, renderers didn't have a registry. */
final class NeoForgeRenderers {
	private NeoForgeRenderers() {
	}

	static void register(IEventBus modBus) {
		// A renderer has to have the same name as what it draws.
		EntityRendererProvider<HologramEntity> renderer = HologramRenderer::new;
		modBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER, Compat.id("hologram"), () -> renderer));
	}
}
