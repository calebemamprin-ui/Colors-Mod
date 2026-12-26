package com.colors.network;

import com.colors.ClassManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: ligar/desligar o modo combate. */
public class ToggleCombatPacket {
    public static void encode(ToggleCombatPacket msg, FriendlyByteBuf buf) {
    }

    public static ToggleCombatPacket decode(FriendlyByteBuf buf) {
        return new ToggleCombatPacket();
    }

    public static void handle(ToggleCombatPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                ClassManager.toggleCombatMode(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
