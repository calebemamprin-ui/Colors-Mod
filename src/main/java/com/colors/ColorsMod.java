package com.colors;

import com.colors.capability.PlayerClassData;
import com.colors.item.ModCreativeTabs;
import com.colors.item.ModItems;
import com.colors.network.ModNetwork;
import com.colors.particle.ModParticles;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ColorsMod.MODID)
public class ColorsMod {
    public static final String MODID = "colors";

    public ColorsMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerCapabilities);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerClassData.class);
    }
}
