package com.colors.particle;

import com.colors.ColorsMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Particulas proprias do mod (as texturas ficam em assets/colors/textures/particle). */
public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ColorsMod.MODID);

    /** Gota/bolha de agua pequena (rastros e respingos). */
    public static final RegistryObject<SimpleParticleType> WATER_BLOB =
            PARTICLES.register("water_blob", () -> new SimpleParticleType(false));
    /** Bolha de agua GRANDE (parede da Onda de Mare). */
    public static final RegistryObject<SimpleParticleType> WATER_WAVE =
            PARTICLES.register("water_wave", () -> new SimpleParticleType(false));
    /** Nucleo brilhante das Esferas d'Agua. */
    public static final RegistryObject<SimpleParticleType> WATER_ORB =
            PARTICLES.register("water_orb", () -> new SimpleParticleType(false));
    /** Espuma branca. */
    public static final RegistryObject<SimpleParticleType> FOAM =
            PARTICLES.register("foam", () -> new SimpleParticleType(false));
    /** Brilho eletrico em forma de estrela (raios). */
    public static final RegistryObject<SimpleParticleType> SPARK =
            PARTICLES.register("spark", () -> new SimpleParticleType(false));
    /** Fogo em blocos de pixel (pequeno e grande). */
    public static final RegistryObject<SimpleParticleType> FIRE_PUFF =
            PARTICLES.register("fire_puff", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FIRE_BIG =
            PARTICLES.register("fire_big", () -> new SimpleParticleType(false));
    /** Agua/espuma ciano em blocos de pixel. */
    public static final RegistryObject<SimpleParticleType> WATER_PUFF =
            PARTICLES.register("water_puff", () -> new SimpleParticleType(false));

    /** Zero Breaker: estilhacos ("shard") e anel ("ring") em vermelho, azul e verde (com preto). */
    public static final java.util.Map<String, RegistryObject<SimpleParticleType>> ZB = new java.util.LinkedHashMap<>();

    static {
        for (String color : new String[]{"red", "blue", "green", "cyan", "darkblue", "yellow"}) {
            for (String kind : new String[]{"shard", "ring", "splat"}) {
                ZB.put(kind + "_" + color, PARTICLES.register("zb_" + kind + "_" + color, () -> new SimpleParticleType(false)));
            }
        }
    }

    /** Fumaca cinza da destruicao, fogo azul do Jet Human e pixels corrompidos do Byn. */
    public static final RegistryObject<SimpleParticleType> SMOKE_PUFF = PARTICLES.register("smoke_puff", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> BLUE_FIRE = PARTICLES.register("blue_fire", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> BLUE_FIRE_BIG = PARTICLES.register("blue_fire_big", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> CORRUPT = PARTICLES.register("corrupt", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> CORRUPT_BIG = PARTICLES.register("corrupt_big", () -> new SimpleParticleType(false));
}
