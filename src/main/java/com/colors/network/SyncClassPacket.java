package com.colors.network;

import com.colors.client.ClientClassData;
import com.colors.data.PlayerClass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: origem do jogador e se o modo combate esta ligado. */
public class SyncClassPacket {
    private final int classId;
    private final boolean combatMode;

    public SyncClassPacket(int classId, boolean combatMode) {
        this.classId = classId;
        this.combatMode = combatMode;
    }

    public static void encode(SyncClassPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.classId);
        buf.writeBoolean(msg.combatMode);
    }

    public static SyncClassPacket decode(FriendlyByteBuf buf) {
        return new SyncClassPacket(buf.readInt(), buf.readBoolean());
    }

    public static void handle(SyncClassPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientClassData.handleSync(PlayerClass.fromId(msg.classId), msg.combatMode));
        ctx.get().setPacketHandled(true);
    }
}
