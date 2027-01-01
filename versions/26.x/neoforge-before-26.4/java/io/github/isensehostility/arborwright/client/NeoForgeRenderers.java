package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Since 26.4, renderers have a registry. */
final class NeoForgeRenderers {
	private NeoForgeRenderers() {
	}

	static void register(IEventBus modBus) {
		modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.hologram, HologramRenderer::new));
	}
}
