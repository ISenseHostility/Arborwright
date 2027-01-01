package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.ModContent;
import io.github.isensehostility.arborwright.StaffPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class FabricClientEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		StaffClient.start();
		FabricRenderers.register(ModContent.hologram, HologramRenderer::new);
		StaffClient.keys().forEach(KeyMappingHelper::registerKeyMapping);
		Arborwright.toServer = action -> ClientPlayNetworking.send(new StaffPayload(action));
	}
}
