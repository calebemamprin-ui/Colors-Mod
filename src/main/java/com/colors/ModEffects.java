package com.colors;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ColorsMod.MODID);

    /**
     * Zero State (dura 4 minutos). O NIVEL do efeito importa: quanto mais alto, maior a chance de Zero Breaker
     * (nivel 255 = garantido), mais forte o proximo Zero Breaker, mais rapida a regeneracao de energia e mais barato
     * o custo das habilidades. Cada Zero Breaker acertado sobe um nivel.
     * Teste: /effect give @s colors:zero_state 240 254
     */
    public static final RegistryObject<MobEffect> ZERO_STATE = EFFECTS.register("zero_state", ZeroStateEffect::new);

    public static class ZeroStateEffect extends MobEffect {
        public ZeroStateEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xE02020);
        }
    }
}
