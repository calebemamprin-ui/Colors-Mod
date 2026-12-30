package com.colors;

import com.colors.capability.PlayerClassData;
import com.colors.combat.ZeroBreaker;
import net.minecraft.server.level.ServerPlayer;

/** Chroma (Colors) e Pulse (Meta Humans). */
public class EnergyManager {
    private static final float REGEN_PER_STEP = 1.0F; // a cada 5 ticks (= 4 por segundo)

    public static int maxEnergy(PlayerClassData data) {
        return 100 + 2 * (data.getLevel() - 1);
    }

    public static void fill(ServerPlayer player) {
        PlayerClassData data = ClassManager.getData(player);
        if (data != null) {
            data.setEnergy(maxEnergy(data));
        }
    }

    /** Chamado a cada 5 ticks pelo servidor. */
    public static void tick(ServerPlayer player) {
        PlayerClassData data = ClassManager.getData(player);
        if (data == null || !data.getPlayerClass().hasEnergy()) {
            return;
        }
        int max = maxEnergy(data);
        if (data.getEnergy() < max) {
            data.setEnergy(Math.min(max, data.getEnergy() + REGEN_PER_STEP * (float) ZeroBreaker.regenMultiplier(player)));
        }
        if ((int) data.getEnergy() != data.getLastSyncedEnergy()) {
            ClassManager.sync(player);
        }
    }
}
