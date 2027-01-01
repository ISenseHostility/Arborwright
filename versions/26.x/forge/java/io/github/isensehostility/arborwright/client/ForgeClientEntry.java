package io.github.isensehostility.arborwright.client;

import io.github.isensehostility.arborwright.Arborwright;
import io.github.isensehostility.arborwright.ForgeEntry;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;

/** A dedicated server never gets here, so this can use client classes. */
public final class ForgeClientEntry {
	private ForgeClientEntry() {
	}

	public static void start(FMLJavaModLoadingContext context) {
		StaffClient.start();
		ForgeRenderers.register(context);
		RegisterKeyMappingsEvent.BUS.addListener(event -> StaffClient.keys().forEach(event::register));
		Arborwright.toServer = action -> ForgeEntry.CHANNEL.send(action, PacketDistributor.SERVER.noArg());
	}
}
