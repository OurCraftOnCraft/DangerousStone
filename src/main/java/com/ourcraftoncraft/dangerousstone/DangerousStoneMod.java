package com.ourcraftoncraft.dangerousstone;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DangerousStoneMod.MODID)
public class DangerousStoneMod {
    public static final String MODID = "dangerousstone";

    public DangerousStoneMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        IEventBus forgeEventBus = MinecraftForge.EVENT_BUS;

        // Register config
        FMLJavaModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, DSConfig.SPEC);

        // Register event handlers
        forgeEventBus.register(StoneBreakEvents.class);
    }
}


