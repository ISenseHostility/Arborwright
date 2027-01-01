package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.FabricEntry;
import io.github.isensehostility.arborwright.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.FriendlyByteBuf;

public final class FabricClientEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		StaffClient.start();
		EntityRendererRegistry.register(ModContent.hologram, HologramRenderer::new);
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModContent.willowStrands, ModContent.willowSapling, ModContent.mapleSapling);
		StaffClient.keys().forEach(KeyBindingHelper::registerKeyBinding);
		Arborwright.toServer = action -> {
			FriendlyByteBuf buffer = PacketByteBufs.create();
			action.write(buffer);
			ClientPlayNetworking.send(FabricEntry.STAFF, buffer);
		};
	}
}
