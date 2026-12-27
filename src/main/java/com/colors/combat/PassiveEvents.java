package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Passivas das origens e memoria do ultimo alvo atacado. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class PassiveEvents {

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();

        // Red: imune a qualquer dano de fogo (fogo, lava, bloco de magma...)
        if (victim instanceof Player && event.getSource().is(DamageTypeTags.IS_FIRE)
                && ClassManager.getPlayerClass((Player) victim) == PlayerClass.RED) {
            event.setCanceled(true);
            return;
        }

        // Lembra quem o jogador atacou por ultimo (as Esferas d'Agua do Blue priorizam esse alvo)
        if (event.getSource().getEntity() instanceof ServerPlayer) {
            ServerPlayer attacker = (ServerPlayer) event.getSource().getEntity();
            if (victim != attacker && victim.isAlive()) {
                PlayerClassData data = ClassManager.getData(attacker);
                if (data != null) {
                    data.setLastTarget(victim.getUUID());
                    data.setLastTargetTick(attacker.level().getGameTime());
                }
            }
        }
    }
}
