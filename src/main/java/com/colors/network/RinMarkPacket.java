package com.colors.network;

import com.colors.client.RinData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: onde fica o que o Rin localizou (seta e coordenadas na tela). */
public class RinMarkPacket {
    private final int x;
    private final int z;
    private final String label;

    public RinMarkPacket(int x, int z, String label) {
        this.x = x;
        this.z = z;
        this.label = label;
    }

    public static void encode(RinMarkPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.x);
        buf.writeInt(msg.z);
        buf.writeUtf(msg.label, 64);
    }

    public static RinMarkPacket decode(FriendlyByteBuf buf) {
        return new RinMarkPacket(buf.readInt(), buf.readInt(), buf.readUtf(64));
    }

    public static void handle(RinMarkPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> RinData.setMarker(msg.x, msg.z, msg.label));
        ctx.get().setPacketHandled(true);
    }
}
