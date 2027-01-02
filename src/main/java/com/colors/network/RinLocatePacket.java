package com.colors.network;

import com.colors.combat.RinAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: o Rin escolheu no menu o que localizar (0 = estrutura, 1 = bioma, 2 = jogador). */
public class RinLocatePacket {
    private final int category;
    private final String key;
    private final String label;

    public RinLocatePacket(int category, String key, String label) {
        this.category = category;
        this.key = key;
        this.label = label;
    }

    public static void encode(RinLocatePacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.category);
        buf.writeUtf(msg.key, 64);
        buf.writeUtf(msg.label, 64);
    }

    public static RinLocatePacket decode(FriendlyByteBuf buf) {
        return new RinLocatePacket(buf.readInt(), buf.readUtf(64), buf.readUtf(64));
    }

    public static void handle(RinLocatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                RinAbilities.locateSelect(player, msg.category, msg.key, msg.label);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
