package com.colors.client;

import com.colors.ColorsMod;
import com.colors.client.particle.GlowParticle;
import com.colors.particle.ModParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Liga cada particula do mod ao seu desenho. Parametros: tamanho, duracao (ticks), gravidade, atrito. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientParticles {

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.WATER_BLOB.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.22F, 16, 0.02F, 0.92F));
        event.registerSpriteSet(ModParticles.WATER_WAVE.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.9F, 24, 0.0F, 0.93F));
        event.registerSpriteSet(ModParticles.WATER_ORB.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.38F, 4, 0.0F, 0.9F));
        event.registerSpriteSet(ModParticles.FOAM.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.6F, 26, -0.01F, 0.95F));
        event.registerSpriteSet(ModParticles.FIRE_PUFF.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.5F, 14, -0.015F, 0.9F));
        event.registerSpriteSet(ModParticles.FIRE_BIG.get(),
                sprites -> new GlowParticle.Provider(sprites, 1.0F, 16, -0.01F, 0.92F));
        event.registerSpriteSet(ModParticles.WATER_PUFF.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.55F, 22, 0.0F, 0.93F));
        for (java.util.Map.Entry<String, net.minecraftforge.registries.RegistryObject<net.minecraft.core.particles.SimpleParticleType>> e
                : ModParticles.ZB.entrySet()) {
            String key = e.getKey();
            event.registerSpriteSet(e.getValue().get(), sprites -> key.startsWith("ring")
                    ? new GlowParticle.Provider(sprites, 1.0F, 14, 0.0F, 0.9F, 4.0F, true)
                    : key.startsWith("splat")
                    ? new GlowParticle.Provider(sprites, 1.6F, 16, 0.0F, 1.0F, 0.0F, true)
                    : new GlowParticle.Provider(sprites, 0.9F, 30, 0.06F, 0.96F, 0.0F, true));
        }
        event.registerSpriteSet(ModParticles.SMOKE_PUFF.get(), sprites -> new GlowParticle.Provider(sprites, 0.9F, 40, -0.008F, 0.95F));
        event.registerSpriteSet(ModParticles.BLUE_FIRE.get(), sprites -> new GlowParticle.Provider(sprites, 0.5F, 14, -0.015F, 0.9F));
        event.registerSpriteSet(ModParticles.BLUE_FIRE_BIG.get(), sprites -> new GlowParticle.Provider(sprites, 1.0F, 16, -0.01F, 0.92F));
        event.registerSpriteSet(ModParticles.CORRUPT.get(), sprites -> new GlowParticle.Provider(sprites, 0.3F, 24, 0.01F, 0.96F));
        event.registerSpriteSet(ModParticles.CORRUPT_BIG.get(), sprites -> new GlowParticle.Provider(sprites, 0.8F, 20, 0.0F, 0.95F));
        event.registerSpriteSet(ModParticles.SPARK.get(),
                sprites -> new GlowParticle.Provider(sprites, 0.3F, 8, 0.0F, 0.9F));
    }
}
