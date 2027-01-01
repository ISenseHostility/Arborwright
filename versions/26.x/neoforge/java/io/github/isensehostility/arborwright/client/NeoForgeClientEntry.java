package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.StaffPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** NeoForge makes this one right after NeoForgeEntry, and skips it on a dedicated server. */
@Mod(value = Arborwright.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
	public NeoForgeClientEntry(IEventBus modBus) {
		StaffClient.start();
		NeoForgeRenderers.register(modBus);
		modBus.addListener((RegisterKeyMappingsEvent event) -> StaffClient.keys().forEach(event::register));
		Arborwright.toServer = action -> ClientPacketDistributor.sendToServer(new StaffPayload(action));
	}
}
