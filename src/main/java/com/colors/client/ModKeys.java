package com.colors.client;

import com.colors.ColorsMod;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ColorsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModKeys {
    // Tecla padrao: R (da para mudar em Opcoes > Controles > Colors)
    public static final KeyMapping COMBAT_MODE =
            new KeyMapping("key.colors.combat_mode", GLFW.GLFW_KEY_R, "key.categories.colors");
    public static final KeyMapping SUMMON =
            new KeyMapping("key.colors.summon_weapons", GLFW.GLFW_KEY_Z, "key.categories.colors");

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(COMBAT_MODE);
        event.register(SUMMON);
    }
}
