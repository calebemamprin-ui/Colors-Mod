package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Tiro da Pistola Azul (servidor). A bala e instantanea e para no primeiro bloco ou criatura. */
public class GunHandler {
    private static final double RANGE = 60.0;

    public static void fire(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PlayerClassData data = ClassManager.getData(player);
        int lvl = data == null ? 1 : data.getLevel();
        double mult = LevelManager.powerMultiplier(lvl);
        boolean charged = ClassManager.isOvercharged(player);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3[] b = Effects.basis(look);
        Vec3 muzzle = eye.add(look.scale(0.9)).add(b[0].scale(0.28)).add(0, -0.22, 0);

        Targeting.Hit hit = Targeting.trace(player, RANGE);
        if (hit == null || hit.entity() == null) {
            Targeting.Hit assisted = Targeting.assist(player, RANGE, 0.8, 0.045);
            if (assisted != null) {
                hit = assisted;
            }
        }
        Vec3 end = hit != null ? hit.pos() : eye.add(look.scale(RANGE));

        Effects.tracer(level, muzzle, end);
        Effects.burst(level, muzzle, ParticleTypes.ELECTRIC_SPARK, 6, 0.08, 0.1);
        Effects.burst(level, muzzle, ParticleTypes.SMOKE, 2, 0.05, 0.01);

        if (hit != null) {
            LivingEntity target = hit.entity();
            if (target != null) {
                target.invulnerableTime = 0; // tiros rapidos nao ficam presos no tempo de invulnerabilidade
                target.hurt(player.damageSources().playerAttack(player), (float) (7.0 * mult));
                if (charged) {
                    // Municao eletrica: o tiro salta para o inimigo mais proximo
                    Set<LivingEntity> exclude = new HashSet<>();
                    exclude.add(target);
                    LivingEntity next = Targeting.nearest(level, player, end, 6.0, exclude);
                    if (next != null) {
                        Vec3 nextPos = next.position().add(0, next.getBbHeight() / 2.0, 0);
                        Effects.lightning(level, end, nextPos, 0.4);
                        next.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
                    }
                }
            }
            level.sendParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 5, 0.15, 0.15, 0.15, 0.2);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 6, 0.15, 0.15, 0.15, 0.1);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.7F, 1.8F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.9F);
    }
}
