package com.colors;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class RpgEvents {

    // Matar monstros hostis da XP igual a vida maxima deles (zumbi = 20 XP)
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy) {
            int xp = Math.max(1, (int) event.getEntity().getMaxHealth());
            LevelManager.addXp(player, xp);
        }
    }
}
