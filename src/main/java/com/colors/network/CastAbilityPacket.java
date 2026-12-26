package com.colors.network;

import com.colors.combat.AbilityHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: o jogador apertou o numero de um slot de habilidade. */
public class CastAbilityPacket {
    private final int slot;

    public CastAbilityPacket(int slot) {
        this.slot = slot;
    }

    public static void encode(CastAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.slot);
    }

    public static CastAbilityPacket decode(FriendlyByteBuf buf) {
        return new CastAbilityPacket(buf.readInt());
    }

    public static void handle(CastAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                AbilityHandler.cast(player, msg.slot);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
