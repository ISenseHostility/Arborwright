package io.github.isensehostility.arborwright;

import io.github.isensehostility.arborwright.client.ForgeClientEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Arborwright.MOD_ID)
public final class ForgeEntry {
	public static final SimpleChannel CHANNEL = ChannelBuilder.named(Compat.id("staff")).networkProtocolVersion(1).simpleChannel()
		.messageBuilder(StaffAction.class).direction(PacketFlow.SERVERBOUND).encoder(StaffAction::write).decoder(StaffAction::read)
		.consumerMainThread((action, context) -> action.handle(context.getSender())).add().build();

	public ForgeEntry(FMLJavaModLoadingContext context) {
		RegisterEvent.getBus(context.getModBusGroup()).addListener(ForgeEntry::register);
		BuildCreativeModeTabContentsEvent.BUS.addListener(ForgeEntry::fillCreativeTabs);
		FMLCommonSetupEvent.getBus(context.getModBusGroup()).addListener(event -> event.enqueueWork(ModContent::finish));
		if (FMLEnvironment.dist.isClient()) {
			ForgeClientEntry.start(context);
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
