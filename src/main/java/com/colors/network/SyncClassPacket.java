package com.colors.network;

import com.colors.client.ClientClassData;
import com.colors.data.PlayerClass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: diz qual e a origem do jogador. */
public class SyncClassPacket {
    private final int classId;

    public SyncClassPacket(int classId) {
        this.classId = classId;
    }

    public static void encode(SyncClassPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.classId);
    }

    public static SyncClassPacket decode(FriendlyByteBuf buf) {
        return new SyncClassPacket(buf.readInt());
    }

    public static void handle(SyncClassPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientClassData.handleSync(PlayerClass.fromId(msg.classId)));
        ctx.get().setPacketHandled(true);
    }
}
