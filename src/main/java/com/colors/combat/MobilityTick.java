package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.capability.PlayerClassData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Colors e Meta Humanos perdem fome 4x mais devagar (so 25% do cansaco normal conta). */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class MobilityTick {
    private static final float HUNGER_FACTOR = 0.25F;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        PlayerClassData data = ClassManager.getData(player);
        if (data != null) {
            JetAbilities.updateFlight(player, data);
        }
        if (data == null || !data.getPlayerClass().hasEnergy()) {
            return;
        }
        FoodData food = player.getFoodData();
        float now = food.getExhaustionLevel();
        float prev = data.getLastExhaustion();
        if (now > prev) {
            food.setExhaustion(prev + (now - prev) * HUNGER_FACTOR);
        }
        data.setLastExhaustion(food.getExhaustionLevel());
        JetAbilities.tickChannel(player, data);
    }
}
