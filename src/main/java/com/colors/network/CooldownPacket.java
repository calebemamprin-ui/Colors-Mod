package com.colors.network;

import com.colors.client.ClientClassData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: uma habilidade entrou em recarga. */
public class CooldownPacket {
    private final int abilityId;
    private final int ticks;

    public CooldownPacket(int abilityId, int ticks) {
        this.abilityId = abilityId;
        this.ticks = ticks;
    }

    public static void encode(CooldownPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.abilityId);
        buf.writeInt(msg.ticks);
    }

    public static CooldownPacket decode(FriendlyByteBuf buf) {
        return new CooldownPacket(buf.readInt(), buf.readInt());
    }

    public static void handle(CooldownPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientClassData.setCooldown(msg.abilityId, msg.ticks));
        ctx.get().setPacketHandled(true);
    }
}
