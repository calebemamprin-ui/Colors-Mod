package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** No modo combate, o botao esquerdo nao quebra blocos nem ataca do jeito normal. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class CombatEvents {

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (ClassManager.isCombatMode(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        if (ClassManager.isCombatMode(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (ClassManager.isCombatMode(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer
                && event.getTarget() instanceof net.minecraft.world.entity.LivingEntity
                && Effects.isSharp(event.getEntity().getMainHandItem())) {
            net.minecraft.server.level.ServerPlayer p = (net.minecraft.server.level.ServerPlayer) event.getEntity();
            Effects.slash(p.serverLevel(), p, (net.minecraft.world.entity.LivingEntity) event.getTarget(), false);
        }
    }
}
