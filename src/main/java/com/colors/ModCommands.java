package com.colors;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Comando so para testes: /colors reset (precisa ser OP / cheats ligados). */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("colors")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("reset").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            ClassManager.reset(player);
                            context.getSource().sendSuccess(() -> Component.literal("Origem resetada."), false);
                            return 1;
                        })));
    }
}
