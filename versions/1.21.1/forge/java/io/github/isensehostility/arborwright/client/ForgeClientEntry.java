package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.ForgeEntry;
import io.github.isensehostility.arborwright.ModContent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.PacketDistributor;

/** A dedicated server never gets here, so this can use client classes. */
public final class ForgeClientEntry {
	private ForgeClientEntry() {
	}

	public static void start(IEventBus modBus) {
		StaffClient.start();
		modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.hologram, HologramRenderer::new));
		modBus.addListener((RegisterKeyMappingsEvent event) -> StaffClient.keys().forEach(event::register));
		Arborwright.toServer = action -> ForgeEntry.CHANNEL.send(action, PacketDistributor.SERVER.noArg());
	}
}
