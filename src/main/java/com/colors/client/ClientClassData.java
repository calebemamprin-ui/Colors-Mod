package com.colors.client;

import com.colors.data.PlayerClass;

/** Guarda no cliente a origem do jogador (sem usar nada exclusivo de cliente). */
public class ClientClassData {
    public static PlayerClass current = PlayerClass.NONE;
    public static boolean awaitingChoice = false;

    public static void handleSync(PlayerClass playerClass) {
        current = playerClass;
        awaitingChoice = (playerClass == PlayerClass.NONE);
    }

    public static void reset() {
        current = PlayerClass.NONE;
        awaitingChoice = false;
    }
}
