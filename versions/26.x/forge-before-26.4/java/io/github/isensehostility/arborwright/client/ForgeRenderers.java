package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.ModContent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Since 26.4, renderers have a registry. */
final class ForgeRenderers {
	private ForgeRenderers() {
	}

	static void register(FMLJavaModLoadingContext context) {
		EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> event.registerEntityRenderer(ModContent.hologram, HologramRenderer::new));
	}
}
