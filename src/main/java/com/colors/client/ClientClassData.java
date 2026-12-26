package com.colors.client;

import com.colors.data.PlayerClass;

/** Guarda no cliente a origem e o modo combate (sem usar nada exclusivo de cliente). */
public class ClientClassData {
    public static PlayerClass current = PlayerClass.NONE;
    public static boolean awaitingChoice = false;
    public static boolean combatMode = false;
    public static int selectedSlot = 0; // slot de habilidade selecionado (0 a 8)

    public static void handleSync(PlayerClass playerClass, boolean combat) {
        current = playerClass;
        awaitingChoice = (playerClass == PlayerClass.NONE);
        combatMode = combat;
    }

    public static void reset() {
        current = PlayerClass.NONE;
        awaitingChoice = false;
        combatMode = false;
        selectedSlot = 0;
    }
}
