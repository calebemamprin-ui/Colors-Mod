package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Ataques que se espalham aos poucos (nao instantaneos): Labareda e Corte de Vento. */
public class ProgressiveAttacks {

    /** Labareda: uma bola de fogo cresce na frente do jogador e, logo depois, explode em um cone que avanca rapido. */
    static boolean flameBurst(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        double range = Math.min(6.0 + lvl * 0.12, 14.0);
        double tan = Math.min(0.8 + lvl * 0.004, 1.2);
        double power = LevelManager.destructionPower(lvl) * 0.8;
        final int charge = 5;
        final double speed = 2.0;
        Set<LivingEntity> hit = new HashSet<>();
        Vec3[] st = new Vec3[2];
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.0F, 0.7F);

        Scheduler.repeat(level, 0, k -> {
            if (player.hasDisconnected() || !player.isAlive()) {
                return false;
            }
            if (k < charge) { // bolinha de fogo na frente do jogador
                Vec3 p = player.getEyePosition().add(player.getLookAngle().scale(1.3)).add(0, -0.3, 0);
                level.sendParticles(ModParticles.FIRE_BIG.get(), p.x, p.y, p.z, 1 + k, 0.1, 0.1, 0.1, 0.01);
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.02);
                return true;
            }
            if (k == charge) { // solta: o cone sai na direcao em que o jogador olha agora
                st[0] = player.getEyePosition();
                st[1] = player.getLookAngle();
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT,
                        SoundSource.PLAYERS, 1.0F, 0.8F);
            }
            Vec3 eye = st[0];
            Vec3 look = st[1];
            Vec3[] b = Effects.basis(look);
            double d0 = (k - charge) * speed;
            double d1 = d0 + speed;
            if (d0 > range) {
                return false;
            }
            boolean blocked = false;
            int to = (int) Math.min(Math.floor(d1), range);
            for (int d = (int) Math.floor(d0) + 1; d <= to; d++) {
                double radius = Math.min(d * tan * 0.6, 5.0);
                int r = (int) Math.ceil(radius);
                Vec3 center = eye.add(look.scale(d));
                for (int a = -r; a <= r; a++) {
                    for (int c = -r; c <= r; c++) {
                        if (a * a + c * c <= radius * radius) {
                            DestructionHelper.tryDestroy(level, BlockPos.containing(center.add(b[0].scale(a)).add(b[1].scale(c))),
                                    player, power);
                        }
                    }
                }
                int points = 6 + d;
                for (int i = 0; i < points; i++) {
                    double ang = level.random.nextDouble() * 2 * Math.PI;
                    double rr = radius * Math.sqrt(level.random.nextDouble());
                    Vec3 p = center.add(b[0].scale(Math.cos(ang) * rr)).add(b[1].scale(Math.sin(ang) * rr));
                    level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 0, look.x, look.y, look.z, 0.25);
                    if (i % 2 == 0) {
                        level.sendParticles(ModParticles.FIRE_PUFF.get(), p.x, p.y, p.z, 0, look.x, look.y, look.z, 0.22);
                    }
                }
                BlockPos cp = BlockPos.containing(center);
                if (!level.getBlockState(cp).getCollisionShape(level, cp).isEmpty()) {
                    blocked = true;
                    break;
                }
            }
            // dano em quem estiver na faixa que a chama acabou de alcancar
            AABB slab = new AABB(eye.add(look.scale(d0)), eye.add(look.scale(d1))).inflate(Math.min(d1 * tan * 0.6, 5.0) + 1.5);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, slab, e -> e != player && e.isAlive())) {
                if (hit.contains(e)) {
                    continue;
                }
                Vec3 rel = e.position().add(0, e.getBbHeight() / 2.0, 0).subtract(eye);
                double along = rel.dot(look);
                if (along < d0 - 0.5 || along > d1 + 0.5 || rel.subtract(look.scale(along)).length() > along * tan + e.getBbWidth()) {
                    continue;
                }
                e.hurt(player.damageSources().playerAttack(player), (float) (5.0 * mult));
                e.setSecondsOnFire(5 + lvl / 10);
                hit.add(e);
            }
            Elements.cook(level, slab);
            return !blocked;
        });
        return true;
    }

    /** Corte de Vento: um projetil rapido (crescente de vento) que corta plantas e blocos fracos pelo caminho. */
    static boolean windSlash(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        PlayerClassData data = ClassManager.getData(player);
        boolean charged = Absorb.charged(player, data);
        double boost = charged ? Absorb.boost(data) : 1.0;
        double range = Math.min(14.0 + lvl * 0.2, 26.0);
        double width = Math.min(1.5 + lvl * 0.03, 3.5) * Math.min(boost, 2.0);
        double power = LevelManager.destructionPower(lvl) * 0.8 * boost;
        final double speed = 2.5;
        Vec3 origin = player.position().add(0, 1.0, 0); // na altura da cintura: pega o mato do chao
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        right = right.lengthSqr() < 1.0E-4 ? Effects.basis(look)[0] : right.normalize();
        Vec3 up = right.cross(look).normalize();
        final Vec3 fRight = right;
        Set<LivingEntity> hit = new HashSet<>();
        boolean[] spent = {false};
        int w = (int) Math.ceil(width);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_SWOOP,
                SoundSource.PLAYERS, 1.2F, 1.4F);

        Scheduler.repeat(level, 0, k -> {
            double d0 = k * speed;
            double d1 = d0 + speed;
            if (d0 > range || player.hasDisconnected()) {
                return false;
            }
            boolean blocked = false;
            int to = (int) Math.min(Math.floor(d1), range);
            int[] debris = {DestructionHelper.DEBRIS_BUDGET};
            for (int d = (int) Math.floor(d0) + 1; d <= to && !blocked; d++) {
                Vec3 center = origin.add(look.scale(d));
                for (int a = -w; a <= w; a++) {
                    for (int c = -1; c <= 1; c++) {
                        DestructionHelper.tryDestroy(level, BlockPos.containing(center.add(fRight.scale(a)).add(up.scale(c))),
                                player, power, debris);
                    }
                }
                BlockPos cp = BlockPos.containing(center);
                blocked = !level.getBlockState(cp).getCollisionShape(level, cp).isEmpty();
            }
            Vec3 pos = origin.add(look.scale(Math.min(d1, range)));
            AABB slab = new AABB(origin.add(look.scale(d0)), pos).inflate(width + 2.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, slab, e -> e != player && e.isAlive())) {
                if (hit.contains(e)) {
                    continue;
                }
                Vec3 rel = e.position().add(0, e.getBbHeight() / 2.0, 0).subtract(origin);
                double along = rel.dot(look);
                if (along < d0 - 0.5 || along > d1 + 0.5 || Math.abs(rel.dot(fRight)) > width + e.getBbWidth() / 2.0
                        || Math.abs(rel.dot(up)) > 1.5 + e.getBbHeight() / 2.0) {
                    continue;
                }
                e.hurt(player.damageSources().playerAttack(player), (float) (7.0 * mult * boost));
                double push = 1.2 * Math.min(boost, 3.0);
                e.setDeltaMovement(e.getDeltaMovement().add(look.x * push, 0.3, look.z * push));
                e.hurtMarked = true;
                hit.add(e);
                if (charged && !spent[0] && data != null) {
                    spent[0] = true;
                    Absorb.spend(player, data, pos);
                }
            }
            // visual: crescente de vento viajando
            for (int i = -3; i <= 3; i++) {
                Vec3 p = pos.add(fRight.scale(i * width * 0.33)).add(look.scale(-Math.abs(i) * 0.25));
                level.sendParticles(Effects.WIND_DUST, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 0, look.x, look.y, look.z, 0.3);
            if (k % 2 == 0) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            }
            return !blocked;
        });
        return true;
    }
}
