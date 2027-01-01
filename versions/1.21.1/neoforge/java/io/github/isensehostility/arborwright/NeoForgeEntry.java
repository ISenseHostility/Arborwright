package io.github.isensehostility.arborwright;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Arborwright.MOD_ID)
public final class NeoForgeEntry {
	public NeoForgeEntry(IEventBus modBus) {
		modBus.addListener(NeoForgeEntry::register);
		modBus.addListener(NeoForgeEntry::fillCreativeTabs);
		modBus.addListener(NeoForgeEntry::registerPayloads);
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModContent::finish));
	}

	private static void register(RegisterEvent event) {
		event.register(Registries.BLOCK, registry -> ModContent.registerBlocks((name, block) -> registry.register(Compat.id(name), block)));
		event.register(Registries.ITEM, registry -> ModContent.registerItems((name, item) -> registry.register(Compat.id(name), item)));
		event.register(Registries.ENTITY_TYPE, registry -> ModContent.registerEntities((name, type) -> registry.register(Compat.id(name), type)));
	}

	private static void fillCreativeTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
			ModContent.plants().forEach(event::accept);
		} else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
			ModContent.tools().forEach(event::accept);
		}
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		event.registrar("1").playToServer(StaffPayload.TYPE, StaffPayload.CODEC, (payload, context) -> payload.action().handle((ServerPlayer) context.player()));
	}
}
