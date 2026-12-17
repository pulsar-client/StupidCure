package com.stupidcure;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(StupidCure.MODID)
public class StupidCure {
    public static final String MODID = "stupidcure";

    public StupidCure(IEventBus modBus, ModContainer container) {
        ModRegistry.BLOCKS.register(modBus);
        ModRegistry.ITEMS.register(modBus);
        ModRegistry.TABS.register(modBus);
        ModRegistry.SERIALIZERS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        NeoForge.EVENT_BUS.register(GameEvents.class);
    }
}
