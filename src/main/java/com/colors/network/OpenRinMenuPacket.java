package com.colors.network;

import com.colors.client.ClientOpen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> Cliente: abre o menu de Localizar do Rin. */
public class OpenRinMenuPacket {
    public static void encode(OpenRinMenuPacket msg, FriendlyByteBuf buf) {
    }

    public static OpenRinMenuPacket decode(FriendlyByteBuf buf) {
        return new OpenRinMenuPacket();
    }

    public static void handle(OpenRinMenuPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientOpen::openRinMenu));
        ctx.get().setPacketHandled(true);
    }
}
