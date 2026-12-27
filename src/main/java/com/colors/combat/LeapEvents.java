package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.capability.PlayerClassData;
import com.colors.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Impacto Trovejante, passo a passo (todo tick, so no servidor):
 * fase 1 = subindo no pulo gigante; ao comecar a cair, e lancado para onde a camera aponta (fase 2);
 * ao encostar em bloco/inimigo/chao, explode em raios.
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class LeapEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        PlayerClassData data = ClassManager.getData(player);
        if (data == null || data.getLeapPhase() == 0) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            data.setLeapPhase(0);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        player.fallDistance = 0; // sem dano de queda durante o ataque
        Vec3 c = player.position().add(0, 1.0, 0);

        if (data.getLeapPhase() == 1) {
            // Subindo
            data.setLeapMaxY(Math.max(data.getLeapMaxY(), player.getY()));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 3, 0.3, 0.6, 0.3, 0.0);
            level.sendParticles(ModParticles.SPARK.get(), c.x, c.y - 0.5, c.z, 1, 0.2, 0.3, 0.2, 0.0);

            long age = now - data.getLeapStart();
            boolean falling = player.getY() < data.getLeapMaxY() - 0.08;
            if ((falling && age >= 4) || age > 45) {
                // Comecou a cair: e lancado para onde a camera esta olhando
                Vec3 look = player.getLookAngle();
                double speed = Math.min(2.0 + data.getLevel() * 0.005, 2.4);
                player.setDeltaMovement(look.scale(speed));
                player.hurtMarked = true;
                data.setLeapPhase(2);
                data.setLeapLaunch(now);

                Effects.lightning(level, c, c.subtract(look.scale(3.0)), 0.6);
                Effects.burst(level, c, ParticleTypes.ELECTRIC_SPARK, 30, 0.5, 0.3);
                Effects.burst(level, c, ModParticles.SPARK.get(), 10, 0.5, 0.1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, 1.7F);
            }
            return;
        }

        // Fase 2: em voo
        Vec3 back = player.getLookAngle().scale(-1.5);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 4, 0.3, 0.4, 0.3, 0.0);
        level.sendParticles(ModParticles.SPARK.get(), c.x + back.x, c.y + back.y, c.z + back.z, 2, 0.3, 0.3, 0.3, 0.0);
        if (now % 2 == 0) {
            Effects.lightning(level, c, c.add(back).add((level.random.nextDouble() - 0.5), (level.random.nextDouble() - 0.5),
                    (level.random.nextDouble() - 0.5)), 0.4);
        }

        long flight = now - data.getLeapLaunch();
        if (flight >= 2) {
            boolean hitBlock = !level.noCollision(player, player.getBoundingBox().inflate(0.3));
            boolean landed = player.onGround();
            boolean hitEntity = !level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.5),
                    e -> e != player && e.isAlive()).isEmpty();
            if (hitBlock || landed || hitEntity || flight > 40) {
                data.setLeapPhase(0);
                AbilityHandler.thunderExplosion(player, data.getLevel());
            }
        }
    }
}
