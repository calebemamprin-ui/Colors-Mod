package com.colors.network;

import com.colors.ColorsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "6";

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
        CHANNEL.registerMessage(id++, CastAbilityPacket.class,
                CastAbilityPacket::encode, CastAbilityPacket::decode, CastAbilityPacket::handle);
        CHANNEL.registerMessage(id++, CooldownPacket.class,
                CooldownPacket::encode, CooldownPacket::decode, CooldownPacket::handle);
        CHANNEL.registerMessage(id++, SummonWeaponsPacket.class,
                SummonWeaponsPacket::encode, SummonWeaponsPacket::decode, SummonWeaponsPacket::handle);
        CHANNEL.registerMessage(id++, HoldAbilityPacket.class,
                HoldAbilityPacket::encode, HoldAbilityPacket::decode, HoldAbilityPacket::handle);
        CHANNEL.registerMessage(id++, OpenRinMenuPacket.class,
                OpenRinMenuPacket::encode, OpenRinMenuPacket::decode, OpenRinMenuPacket::handle);
        CHANNEL.registerMessage(id++, RinLocatePacket.class,
                RinLocatePacket::encode, RinLocatePacket::decode, RinLocatePacket::handle);
        CHANNEL.registerMessage(id++, RinMarkPacket.class,
                RinMarkPacket::encode, RinMarkPacket::decode, RinMarkPacket::handle);
        CHANNEL.registerMessage(id++, RinMarksPacket.class,
                RinMarksPacket::encode, RinMarksPacket::decode, RinMarksPacket::handle);
    }

    public static void sendToPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
