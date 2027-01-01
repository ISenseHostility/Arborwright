package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Compat;
import io.github.isensehostility.arborwright.HologramEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

/** Before 26.4, renderers didn't have a registry. */
final class ForgeRenderers {
	private ForgeRenderers() {
	}

	static void register(FMLJavaModLoadingContext context) {
		// A renderer has to have the same name as what it draws.
		EntityRendererProvider<HologramEntity> renderer = HologramRenderer::new;
		RegisterEvent.getBus(context.getModBusGroup()).addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER, Compat.id("hologram"), () -> renderer));
	}
}
