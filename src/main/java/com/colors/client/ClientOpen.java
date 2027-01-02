package com.colors.client;

import net.minecraft.client.Minecraft;

/** Abre telas do cliente (chamado pelos pacotes via DistExecutor). */
public class ClientOpen {
    public static void openRinMenu() {
        Minecraft.getInstance().setScreen(new RinMenuScreen());
    }
}
