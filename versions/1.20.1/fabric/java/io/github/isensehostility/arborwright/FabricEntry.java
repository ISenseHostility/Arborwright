package io.github.isensehostility.arborwright;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;

public final class FabricEntry implements ModInitializer {
	/** The name of the packets that carry a {@link StaffAction}. */
	public static final ResourceLocation STAFF = Compat.id("staff");

	@Override
	public void onInitialize() {
		ModContent.registerBlocks((name, block) -> Registry.register(BuiltInRegistries.BLOCK, Compat.id(name), block));
		ModContent.registerItems((name, item) -> Registry.register(BuiltInRegistries.ITEM, Compat.id(name), item));
		ModContent.registerEntities((name, type) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, Compat.id(name), type));
		ModContent.finish();
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(tab -> ModContent.plants().forEach(tab::accept));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> ModContent.tools().forEach(tab::accept));
		ServerPlayNetworking.registerGlobalReceiver(STAFF, (server, player, handler, buffer, sender) -> {
			StaffAction action = StaffAction.read(buffer);
			server.execute(() -> action.handle(player));
		});
	}
}
