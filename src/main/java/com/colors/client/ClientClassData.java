package com.colors.client;

import com.colors.data.Ability;
import com.colors.data.PlayerClass;

/** Estado do jogador no cliente (sem usar nada exclusivo de cliente). */
public class ClientClassData {
    public static PlayerClass current = PlayerClass.NONE;
    public static boolean awaitingChoice = false;
    public static boolean combatMode = false;
    public static int level = 1;
    public static int xp = 0;
    public static int energy = 0;
    public static int maxEnergy = 100;

    // Recarga das habilidades (em milissegundos reais)
    private static final long[] cooldownEndMs = new long[Ability.values().length];

    // Ultimo slot apertado (para mostrar o nome da habilidade por uns segundos)
    public static int lastPressedSlot = -1;
    public static long lastPressedMs = 0;

    public static void handleSync(PlayerClass playerClass, boolean combat, int lvl, int exp, int en, int maxEn) {
        current = playerClass;
        awaitingChoice = (playerClass == PlayerClass.NONE);
        combatMode = combat;
        level = lvl;
        xp = exp;
        energy = en;
        maxEnergy = maxEn;
    }

    public static void setCooldown(int abilityId, int ticks) {
        if (abilityId >= 0 && abilityId < cooldownEndMs.length) {
            cooldownEndMs[abilityId] = System.currentTimeMillis() + ticks * 50L;
        }
    }

    public static long cooldownRemainingMs(int abilityId) {
        if (abilityId < 0 || abilityId >= cooldownEndMs.length) {
            return 0;
        }
        return Math.max(0, cooldownEndMs[abilityId] - System.currentTimeMillis());
    }

    public static void reset() {
        current = PlayerClass.NONE;
        awaitingChoice = false;
        combatMode = false;
        level = 1;
        xp = 0;
        energy = 0;
        maxEnergy = 100;
        lastPressedSlot = -1;
        for (int i = 0; i < cooldownEndMs.length; i++) {
            cooldownEndMs[i] = 0;
        }
    }
}
