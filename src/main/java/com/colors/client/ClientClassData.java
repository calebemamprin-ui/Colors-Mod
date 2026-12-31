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

    /**
     * Relogio do jogo no cliente (atualizado todo tick pelo ClientEvents).
     * As recargas usam ticks do jogo, assim ficam iguais ao servidor mesmo com lag ou jogo pausado.
     */
    public static long clientTick = 0;
    public static int jumpStreak = 0;       // pulos seguidos (nivel 10+)
    public static long lastJumpTick = 0;
    private static final long[] cooldownEndTick = new long[Ability.values().length];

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
        if (abilityId >= 0 && abilityId < cooldownEndTick.length) {
            cooldownEndTick[abilityId] = clientTick + ticks;
        }
    }

    public static long cooldownRemainingTicks(int abilityId) {
        if (abilityId < 0 || abilityId >= cooldownEndTick.length) {
            return 0;
        }
        return Math.max(0, cooldownEndTick[abilityId] - clientTick);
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
        for (int i = 0; i < cooldownEndTick.length; i++) {
            cooldownEndTick[i] = 0;
        }
    }
}
