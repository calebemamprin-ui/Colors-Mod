package com.colors;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ColorsMod.MODID);

    /** Zero Taker: dura 4 minutos e aumenta bastante a chance de acertar um Zero Breaker. */
    public static final RegistryObject<MobEffect> ZERO_TAKER = EFFECTS.register("zero_taker", ZeroTakerEffect::new);

    public static class ZeroTakerEffect extends MobEffect {
        public ZeroTakerEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xE02020);
        }
    }
}
