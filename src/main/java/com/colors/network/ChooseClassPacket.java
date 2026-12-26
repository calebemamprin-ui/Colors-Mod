package com.colors.network;

import com.colors.ClassManager;
import com.colors.data.PlayerClass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: o jogador escolheu uma origem. */
public class ChooseClassPacket {
    private final int classId;

    public ChooseClassPacket(int classId) {
        this.classId = classId;
    }

    public static void encode(ChooseClassPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.classId);
    }

    public static ChooseClassPacket decode(FriendlyByteBuf buf) {
        return new ChooseClassPacket(buf.readInt());
    }

    public static void handle(ChooseClassPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                ClassManager.choose(player, PlayerClass.fromId(msg.classId));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
