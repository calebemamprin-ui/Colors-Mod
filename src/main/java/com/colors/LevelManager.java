package com.colors;

import com.colors.capability.PlayerClassData;
import com.colors.data.Ability;
import com.colors.data.PlayerClass;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class LevelManager {
    public static final int MAX_LEVEL = 100;

    /** XP necessario para sair do nivel informado para o proximo. */
    public static int xpForNext(int level) {
        return 100 + (level - 1) * 50;
    }

    /** Dureza maxima de bloco que seus ataques conseguem destruir. */
    public static double destructionPower(int level) {
        return 1.5 + 0.3 * (level - 1);
    }

    /** Multiplicador do dano e da cura das habilidades. */
    public static double powerMultiplier(int level) {
        return 1.0 + 0.04 * (level - 1);
    }

    public static void addXp(ServerPlayer player, int amount) {
        PlayerClassData data = ClassManager.getData(player);
        if (data == null || data.getPlayerClass() == PlayerClass.NONE || amount <= 0) {
            return;
        }
        if (data.getLevel() >= MAX_LEVEL) {
            return;
        }
        int oldLevel = data.getLevel();
        int xp = data.getXp() + amount;
        while (data.getLevel() < MAX_LEVEL && xp >= xpForNext(data.getLevel())) {
            xp -= xpForNext(data.getLevel());
            data.setLevel(data.getLevel() + 1);
        }
        if (data.getLevel() >= MAX_LEVEL) {
            xp = 0;
        }
        data.setXp(xp);
        if (data.getLevel() > oldLevel) {
            announceLevelUp(player, data, oldLevel);
        }
        ClassManager.sync(player);
    }

    public static void setLevel(ServerPlayer player, int level) {
        PlayerClassData data = ClassManager.getData(player);
        if (data == null) {
            return;
        }
        data.setLevel(Math.max(1, Math.min(MAX_LEVEL, level)));
        data.setXp(0);
        ClassManager.applyAttributes(player);
        ClassManager.sync(player);
    }

    private static void announceLevelUp(ServerPlayer player, PlayerClassData data, int oldLevel) {
        ClassManager.applyAttributes(player);
        player.sendSystemMessage(Component.literal("Voc\u00ea subiu para o n\u00edvel " + data.getLevel() + "!"));
        for (Ability ability : Ability.forClass(data.getPlayerClass())) {
            if (ability.unlockLevel > oldLevel && ability.unlockLevel <= data.getLevel()) {
                player.sendSystemMessage(Component.literal("Nova habilidade desbloqueada: " + ability.displayName));
            }
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
