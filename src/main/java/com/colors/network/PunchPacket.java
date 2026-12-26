package com.colors.network;

import com.colors.combat.CombatHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: o jogador deu um soco (M1 no modo combate). */
public class PunchPacket {
    public static void encode(PunchPacket msg, FriendlyByteBuf buf) {
    }

    public static PunchPacket decode(FriendlyByteBuf buf) {
        return new PunchPacket();
    }

    public static void handle(PunchPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                CombatHandler.punch(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
