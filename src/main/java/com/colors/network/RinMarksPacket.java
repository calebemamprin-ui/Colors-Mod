package com.colors.network;

import com.colors.client.RinData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: marcas que so o Rin ve (tipo 1 = ponto fraco, 2 = Zero, 3 = chao marcado). */
public class RinMarksPacket {
    private final int type;
    private final int[] ids;
    private final int x, y, z, radius, duration;

    public RinMarksPacket(int type, int[] ids, int x, int y, int z, int radius, int duration) {
        this.type = type;
        this.ids = ids;
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.duration = duration;
    }

    public static void encode(RinMarksPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.type);
        buf.writeVarIntArray(msg.ids);
        buf.writeInt(msg.x);
        buf.writeInt(msg.y);
        buf.writeInt(msg.z);
        buf.writeInt(msg.radius);
        buf.writeInt(msg.duration);
    }

    public static RinMarksPacket decode(FriendlyByteBuf buf) {
        return new RinMarksPacket(buf.readInt(), buf.readVarIntArray(), buf.readInt(), buf.readInt(), buf.readInt(),
                buf.readInt(), buf.readInt());
    }

    public static void handle(RinMarksPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> RinData.applyMarks(msg.type, msg.ids, msg.x, msg.y, msg.z, msg.radius, msg.duration));
        ctx.get().setPacketHandled(true);
    }
}
