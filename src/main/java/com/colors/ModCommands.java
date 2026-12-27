package com.colors;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Comandos de teste (precisam de OP / cheats):
 * /colors reset        apaga origem, nivel e XP
 * /colors kit          entrega as armas da sua origem
 * /colors level <n>    define o nivel
 * /colors xp <n>       da XP
 */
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
                        }))
                        .then(Commands.literal("kit").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            ClassManager.giveStarterItems(player);
                            context.getSource().sendSuccess(() -> Component.literal("Itens da sua origem entregues."), false);
                            return 1;
                        }))
                        .then(Commands.literal("level")
                                .then(Commands.argument("nivel", IntegerArgumentType.integer(1, LevelManager.MAX_LEVEL))
                                        .executes(context -> {
                                            int level = IntegerArgumentType.getInteger(context, "nivel");
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            LevelManager.setLevel(player, level);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("N\u00edvel definido para " + level), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("xp")
                                .then(Commands.argument("quantidade", IntegerArgumentType.integer(1, 1000000))
                                        .executes(context -> {
                                            int amount = IntegerArgumentType.getInteger(context, "quantidade");
                                            ServerPlayer player = context.getSource().getPlayerOrException();
                                            LevelManager.addXp(player, amount);
                                            context.getSource().sendSuccess(
                                                    () -> Component.literal("+" + amount + " XP"), false);
                                            return 1;
                                        }))));
    }
}
