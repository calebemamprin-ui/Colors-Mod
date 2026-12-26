package com.colors.network;

import com.colors.ColorsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ColorsMod.MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncClassPacket.class,
                SyncClassPacket::encode, SyncClassPacket::decode, SyncClassPacket::handle);
        CHANNEL.registerMessage(id++, ChooseClassPacket.class,
                ChooseClassPacket::encode, ChooseClassPacket::decode, ChooseClassPacket::handle);
        CHANNEL.registerMessage(id++, ToggleCombatPacket.class,
                ToggleCombatPacket::encode, ToggleCombatPacket::decode, ToggleCombatPacket::handle);
        CHANNEL.registerMessage(id++, PunchPacket.class,
                PunchPacket::encode, PunchPacket::decode, PunchPacket::handle);
    }

    public static void sendToPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
