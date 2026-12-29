package com.colors.network;

import com.colors.combat.WeaponManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> Servidor: invocar ou guardar as armas da origem (tecla Z). */
public class SummonWeaponsPacket {
    public static void encode(SummonWeaponsPacket msg, FriendlyByteBuf buf) {
    }

    public static SummonWeaponsPacket decode(FriendlyByteBuf buf) {
        return new SummonWeaponsPacket();
    }

    public static void handle(SummonWeaponsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                WeaponManager.toggle(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
