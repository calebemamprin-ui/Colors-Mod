package com.colors.network;

import com.colors.client.ClientClassData;
import com.colors.data.PlayerClass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: estado do jogador (origem, modo combate, nivel, XP, energia). */
public class SyncClassPacket {
    private final int classId;
    private final boolean combatMode;
    private final int level;
    private final int xp;
    private final int energy;
    private final int maxEnergy;

    public SyncClassPacket(int classId, boolean combatMode, int level, int xp, int energy, int maxEnergy) {
        this.classId = classId;
        this.combatMode = combatMode;
        this.level = level;
        this.xp = xp;
        this.energy = energy;
        this.maxEnergy = maxEnergy;
    }

    public static void encode(SyncClassPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.classId);
        buf.writeBoolean(msg.combatMode);
        buf.writeInt(msg.level);
        buf.writeInt(msg.xp);
        buf.writeInt(msg.energy);
        buf.writeInt(msg.maxEnergy);
    }

    public static SyncClassPacket decode(FriendlyByteBuf buf) {
        return new SyncClassPacket(buf.readInt(), buf.readBoolean(), buf.readInt(), buf.readInt(),
                buf.readInt(), buf.readInt());
    }

    public static void handle(SyncClassPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientClassData.handleSync(PlayerClass.fromId(msg.classId), msg.combatMode,
                msg.level, msg.xp, msg.energy, msg.maxEnergy));
        ctx.get().setPacketHandled(true);
    }
}
