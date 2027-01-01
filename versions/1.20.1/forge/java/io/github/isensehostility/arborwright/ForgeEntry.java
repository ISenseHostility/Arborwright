package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.client.ForgeClientEntry;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Arborwright.MOD_ID)
public final class ForgeEntry {
	private static final String PROTOCOL = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Compat.id("staff"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

	/** NeoForge 1.20.1 and older Forge builds can't pass the context in, so ask for it. This works on all of them. */
	@SuppressWarnings("removal")
	public ForgeEntry() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		modBus.addListener(ForgeEntry::register);
		modBus.addListener(ForgeEntry::fillCreativeTabs);
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModContent::finish));
		CHANNEL.registerMessage(0, StaffAction.class, StaffAction::write, StaffAction::read, (action, context) -> {
			context.get().enqueueWork(() -> action.handle(context.get().getSender()));
			context.get().setPacketHandled(true);
		}, Optional.of(NetworkDirection.PLAY_TO_SERVER));
		if (FMLEnvironment.dist.isClient()) {
			ForgeClientEntry.start(modBus);
		}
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
}
