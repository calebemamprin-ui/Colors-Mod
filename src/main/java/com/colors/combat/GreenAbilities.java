package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.combat.Targeting.Hit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Habilidades do Green: vento e absorcao (servidor). */
public class GreenAbilities {

    /** Lamina de vento: alcance e largura crescem com o nivel; corta blocos fracos ate bater em algo duro. */
    static boolean windSlash(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3[] b = Effects.basis(look);
        double range = Math.min(14.0 + lvl * 0.2, 26.0);
        PlayerClassData data = ClassManager.getData(player);
        boolean charged = Absorb.charged(player, data);
        double boost = charged ? Absorb.boost(data) : 1.0;
        double width = Math.min(1.5 + lvl * 0.03, 3.5) * Math.min(boost, 2.0);
        double power = LevelManager.destructionPower(lvl) * 0.4 * boost;
        int[] debris = {DestructionHelper.DEBRIS_BUDGET};
        int r = (int) Math.ceil(width * 0.6);

        double reach = range;
        for (int d = 1; d <= (int) range; d++) {
            Vec3 center = eye.add(look.scale(d));
            for (int a = -r; a <= r; a++) {
                for (int c = -r; c <= r; c++) {
                    if (a * a + c * c > r * r) {
                        continue;
                    }
                    Vec3 p = center.add(b[0].scale(a)).add(b[1].scale(c));
                    DestructionHelper.tryDestroy(level, BlockPos.containing(p), player, power, debris);
                }
            }
            BlockPos cp = BlockPos.containing(center);
            if (!level.getBlockState(cp).getCollisionShape(level, cp).isEmpty()) {
                reach = d;
                break;
            }
        }

        boolean hitAny = false;
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(reach), e -> e != player && e.isAlive());
        for (LivingEntity e : targets) {
            Vec3 rel = e.position().add(0, e.getBbHeight() / 2.0, 0).subtract(eye);
            double along = rel.dot(look);
            if (along < 0 || along > reach) {
                continue;
            }
            double side = rel.subtract(look.scale(along)).length();
            if (side > width + e.getBbWidth() / 2.0) {
                continue;
            }
            e.hurt(player.damageSources().playerAttack(player), (float) (7.0 * mult * boost));
            hitAny = true;
            double push = 1.2 * Math.min(boost, 3.0);
            e.setDeltaMovement(e.getDeltaMovement().add(look.x * push, 0.3, look.z * push));
            e.hurtMarked = true;
        }

        // Visual: arcos de vento ao longo do caminho
        for (double d = 1.5; d <= reach; d += 1.5) {
            Vec3 c = eye.add(0, -0.3, 0).add(look.scale(d));
            for (int i = -2; i <= 2; i++) {
                Vec3 p = c.add(b[0].scale(i * width * 0.4)).add(b[1].scale(-Math.abs(i) * 0.15));
                level.sendParticles(Effects.WIND_DUST, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 0, look.x, look.y, look.z, 0.3);
            if (((int) (d / 1.5)) % 3 == 0) {
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            }
        }
        if (charged && hitAny) {
            Absorb.spend(player, data, eye.add(look.scale(reach * 0.5)));
        }
        sound(level, player.position(), SoundEvents.PHANTOM_SWOOP, 1.2F, 1.4F);
        return true;
    }

    /** Puxa os inimigos para o ponto mirado. */
    static boolean vortex(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Hit hit = Targeting.trace(player, Math.min(25.0 + lvl * 0.3, 40.0));
        Vec3 center = hit != null ? hit.pos()
                : player.getEyePosition().add(player.getLookAngle().scale(12.0));
        double radius = Math.min(5.0 + lvl * 0.05, 8.0);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius), e -> e != player && e.isAlive());
        for (LivingEntity e : targets) {
            Vec3 to = center.add(0, 1.0, 0).subtract(e.position());
            if (to.length() > radius || to.lengthSqr() < 0.01) {
                continue;
            }
            e.setDeltaMovement(to.normalize().scale(1.0).add(0, 0.25, 0));
            e.hurtMarked = true;
            e.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }

        for (int k = 0; k < 4; k++) {
            Effects.spiral(level, center, radius * (0.3 + 0.17 * k), 3.5, 2.5, 30,
                    k % 2 == 0 ? Effects.WIND_DUST : ParticleTypes.CLOUD, k * 1.5);
        }
        Effects.ring(level, center.add(0, 0.2, 0), radius, 36, Effects.WIND_DUST);
        Effects.burst(level, center.add(0, 1.0, 0), ParticleTypes.CLOUD, 30, 0.8, 0.1);
        sound(level, center, SoundEvents.ENDER_DRAGON_FLAP, 1.2F, 0.8F);
        return true;
    }

    /** Ativa a Absorcao (o efeito acontece no PassiveEvents). */
    static boolean absorb(ServerPlayer player, PlayerClassData data, long now, int lvl) {
        ServerLevel level = player.serverLevel();
        int duration = Math.min(120 + lvl * 2, 400);
        data.setAbsorbEnd(now + duration);
        data.setAbsorbCharge(0);
        Vec3 c = player.position().add(0, 1.0, 0);
        Effects.sphere(level, c, 1.5, 40, Effects.WIND_DUST);
        Effects.ring(level, player.position().add(0, 0.1, 0), 2.0, 24, Effects.WIND_DUST);
        Effects.spiral(level, player.position(), 0.9, 2.2, 2.0, 28, ParticleTypes.CLOUD, 0.0);
        sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.8F, 1.4F);
        player.displayClientMessage(Component.literal("Absor\u00e7\u00e3o ativa por " + (duration / 20) + "s"), true);
        return true;
    }

    /** Impulso para frente que empurra para os lados quem estiver no caminho; sem dano de queda. */
    static boolean windDash(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();

        AABB path = player.getBoundingBox().expandTowards(dir.scale(6.0)).inflate(0.8);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, path, e -> e != player && e.isAlive());
        for (LivingEntity e : targets) {
            double sign = e.position().subtract(player.position()).dot(side) >= 0 ? 1.0 : -1.0;
            e.setDeltaMovement(side.scale(sign * 0.9).add(0, 0.3, 0));
            e.hurtMarked = true;
            e.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
        }

        Vec3 from = player.position().add(0, 0.8, 0);
        for (double d = 0; d <= 6.0; d += 0.5) {
            Vec3 p = from.add(dir.scale(d));
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.25, 0.25, 0.25, 0.02);
            level.sendParticles(Effects.WIND_DUST, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.0);
        }
        player.setDeltaMovement(dir.x * 2.0, dir.y * 2.0 + 0.2, dir.z * 2.0);
        player.hurtMarked = true;
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
        sound(level, player.position(), SoundEvents.PHANTOM_SWOOP, 1.0F, 1.0F);
        return true;
    }

    /** Furacao: um tornado que dura varios segundos, anda para a frente e levanta inimigos e blocos. */
    static boolean hurricane(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        double radius = Math.min(5.0 + lvl * 0.05, 8.0);
        int duration = Math.min(100 + lvl * 2, 200);
        double power = LevelManager.destructionPower(lvl) * 0.8;
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        Vec3 dir = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3[] c = {player.position().add(dir.scale(2.0))};
        int[] lifted = {0};
        sound(level, c[0], SoundEvents.ENDER_DRAGON_FLAP, 1.6F, 0.6F);

        Scheduler.repeat(level, 0, k -> {
            if (k >= duration || player.hasDisconnected()) {
                return false;
            }
            Vec3 nextC = c[0].add(dir.scale(0.22)); // avanca devagar, parando em paredes
            BlockPos fp = BlockPos.containing(nextC.x, nextC.y, nextC.z);
            if (level.getBlockState(fp).getCollisionShape(level, fp).isEmpty()
                    && level.getBlockState(fp.above()).getCollisionShape(level, fp.above()).isEmpty()) {
                c[0] = nextC;
            }
            Vec3 center = c[0];

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(radius, 8.0, radius), e -> e != player && e.isAlive())) {
                Vec3 rel = e.position().subtract(center);
                double horiz = Math.hypot(rel.x, rel.z);
                if (horiz > radius) {
                    continue;
                }
                Vec3 tangent = horiz > 0.01 ? new Vec3(-rel.z, 0, rel.x).normalize().scale(0.35) : Vec3.ZERO;
                Vec3 inward = horiz > 0.5 ? new Vec3(-rel.x, 0, -rel.z).normalize().scale(0.12) : Vec3.ZERO;
                double upward = rel.y < 9.0 ? 0.5 : 0.0;
                e.setDeltaMovement(tangent.x + inward.x, upward, tangent.z + inward.z);
                e.hurtMarked = true;
                if (k % 10 == 0) {
                    e.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
                }
            }
            if (k % 2 == 0 && lifted[0] < 24) {
                lifted[0] += Elements.lift(level, player, center, radius, 2, power, 0.9);
            }
            if (k % 2 == 0) {
                for (int j = 0; j < 3; j++) {
                    Effects.spiral(level, center, 1.2 + j * 1.1, 8.0, 2.5, 14,
                            j % 2 == 0 ? Effects.WIND_DUST : ParticleTypes.CLOUD, k * 0.5 + j);
                }
            }
            if (k % 8 == 0) {
                sound(level, center, SoundEvents.ENDER_DRAGON_FLAP, 1.0F, 0.7F);
            }
            return true;
        });
        return true;
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
