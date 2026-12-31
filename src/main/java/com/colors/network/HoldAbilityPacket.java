package com.colors.network;

import com.colors.combat.JetAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: a tecla de uma habilidade esta sendo SEGURADA (enviado todo tick enquanto segura). */
public class HoldAbilityPacket {
    private final int slot;

    public HoldAbilityPacket(int slot) {
        this.slot = slot;
    }

    public static void encode(HoldAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.slot);
    }

    public static HoldAbilityPacket decode(FriendlyByteBuf buf) {
        return new HoldAbilityPacket(buf.readInt());
    }

    public static void handle(HoldAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                JetAbilities.hold(player, msg.slot);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
