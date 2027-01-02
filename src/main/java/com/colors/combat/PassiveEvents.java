package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.colors.EnergyManager;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Passivas das origens e memoria do ultimo alvo atacado. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class PassiveEvents {

    // Green: com Absorcao ativa, 70% do dano vira vida (metade) e energia
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        PlayerClassData data = ClassManager.getData(player);
        if (data != null && data.getPlayerClass() == PlayerClass.JET_HUMAN) {
            // Jet Human: levar dano consome um pouco de Pulse
            data.setEnergy(Math.max(0.0F, data.getEnergy() - event.getAmount() * 0.8F));
        }
        if (data == null || player.level().getGameTime() >= data.getAbsorbEnd()) {
            return;
        }
        float absorbed = event.getAmount() * 0.7F;
        event.setAmount(event.getAmount() - absorbed);
        player.heal(absorbed * 0.5F);
        data.setAbsorbCharge(Math.min(60.0F, data.getAbsorbCharge() + absorbed));
        data.setEnergy(Math.min(EnergyManager.maxEnergy(data), data.getEnergy() + absorbed * 1.5F));
        player.serverLevel().sendParticles(Effects.WIND_DUST, player.getX(), player.getY() + 1.0, player.getZ(),
                12, 0.5, 0.7, 0.5, 0.0);
    }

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

    // Rin: golpes do Rin em alvos marcados com o Ponto Fraco causam o dobro de dano
    @SubscribeEvent
    public static void onWeakPointHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer attacker = (ServerPlayer) event.getSource().getEntity();
        PlayerClassData data = ClassManager.getData(attacker);
        if (data == null || data.getPlayerClass() != PlayerClass.RIN) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (data.markType(victim.getUUID(), attacker.level().getGameTime()) == 1) {
            event.setAmount(event.getAmount() * 2.0F);
            attacker.serverLevel().sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6,
                    victim.getZ(), 12, 0.3, 0.3, 0.3, 0.3);
            attacker.serverLevel().sendParticles(Effects.YELLOW_DUST, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6,
                    victim.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
        }
    }
}
