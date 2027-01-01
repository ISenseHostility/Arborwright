package io.github.isensehostility.arborwright;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;

public final class FabricEntry implements ModInitializer {
	@Override
	public void onInitialize() {
		ModContent.registerBlocks((name, block) -> Registry.register(BuiltInRegistries.BLOCK, Compat.id(name), block));
		ModContent.registerItems((name, item) -> Registry.register(BuiltInRegistries.ITEM, Compat.id(name), item));
		ModContent.registerEntities((name, type) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, Compat.id(name), type));
		ModContent.finish();
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(tab -> ModContent.plants().forEach(tab::accept));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> ModContent.tools().forEach(tab::accept));
		PayloadTypeRegistry.serverboundPlay().register(StaffPayload.TYPE, StaffPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StaffPayload.TYPE, (payload, context) -> payload.action().handle(context.player()));
	}
}
