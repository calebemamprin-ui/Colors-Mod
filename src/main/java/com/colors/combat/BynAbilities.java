package com.colors.combat;

import com.colors.LevelManager;
import com.colors.combat.Targeting.Hit;
import com.colors.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Habilidades do Byn: corrupcao (pixels pretos). So ataque e controle: sem buffs nem defesa. Atordoa e cega ate 2s. */
public class BynAbilities {

    private static int stun(int lvl) {
        return Math.min(40, 20 + lvl / 2);
    }

    private static void pixels(ServerLevel level, Vec3 c, double spread, int count) {
        level.sendParticles(ModParticles.CORRUPT.get(), c.x, c.y, c.z, count, spread, spread, spread, 0.05);
        level.sendParticles(Effects.BLACK_DUST, c.x, c.y, c.z, count / 3 + 1, spread, spread, spread, 0.0);
        level.sendParticles(Effects.DARKBLUE_DUST, c.x, c.y, c.z, count / 4 + 1, spread, spread, spread, 0.0);
    }

    private static void bigPixels(ServerLevel level, Vec3 c, double spread, int count) {
        level.sendParticles(ModParticles.CORRUPT_BIG.get(), c.x, c.y, c.z, count, spread, spread, spread, 0.04);
    }

    // ------------------------------------------------------------------ ESFERA CORROMPIDA (icone do Byn)

    static boolean ball(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3[] st = {player.getEyePosition().add(look.scale(1.2)).add(0, -0.3, 0)};
        Vec3 vel = look.scale(1.3);
        double radius = Math.min(1.0 + lvl * 0.02, 1.8);
        sound(level, player.position(), SoundEvents.WITHER_SHOOT, 0.8F, 1.6F);
        Scheduler.repeat(level, 0, k -> {
            Vec3 pos = st[0];
            if (k > 45 || player.hasDisconnected()) {
                ballBurst(level, player, pos, mult, lvl, null);
                return false;
            }
            Vec3 next = pos.add(vel);
            BlockHitResult bh = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            LivingEntity hit = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(radius),
                    e -> e != player && e.isAlive() && !e.isSpectator())) {
                hit = e;
                break;
            }
            if (hit != null || bh.getType() != HitResult.Type.MISS) {
                ballBurst(level, player, hit != null ? pos : bh.getLocation(), mult, lvl, hit);
                return false;
            }
            st[0] = next;
            bigPixels(level, next, radius * 0.5, 3);
            pixels(level, next, radius * 0.8, 10);
            return true;
        });
        return true;
    }

    private static void ballBurst(ServerLevel level, ServerPlayer player, Vec3 at, double mult, int lvl, LivingEntity direct) {
        double splash = 3.0 + Math.min(lvl * 0.03, 1.5);
        if (direct != null) {
            direct.hurt(player.damageSources().playerAttack(player), (float) (8.0 * mult));
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(splash),
                e -> e != player && e.isAlive())) {
            if (e != direct) {
                e.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
            }
            Corruption.corrupt(e, stun(lvl));
        }
        DestructionHelper.destroySphere(level, player, at, 2.2, LevelManager.destructionPower(lvl) * 0.6);
        bigPixels(level, at, splash * 0.5, 25);
        pixels(level, at, splash * 0.7, 90);
        Effects.shockwave(level, at.add(0, 0.2, 0), splash, 30, ModParticles.CORRUPT.get());
        Effects.sphere(level, at, splash * 0.6, 30, Effects.DARKBLUE_DUST);
        sound(level, at, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.6F);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.6F, 0.6F);
    }

    // ------------------------------------------------------------------ RAIO DE GLITCH

    static boolean beam(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = Math.min(30.0 + lvl * 0.3, 45.0);
        Hit hit = Targeting.trace(player, range);
        Vec3 end = hit != null ? hit.pos() : eye.add(look.scale(range));
        Vec3 start = eye.add(0, -0.25, 0).add(look.scale(0.8));
        double len = end.subtract(start).length();
        for (double d = 0; d <= len; d += 0.6) {
            Vec3 p = start.add(look.scale(d));
            level.sendParticles(ModParticles.CORRUPT.get(), p.x, p.y, p.z, 1, 0.08, 0.08, 0.08, 0.0);
            level.sendParticles(Effects.BLACK_DUST, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        if (hit != null) {
            if (hit.entity() != null) {
                hit.entity().hurt(player.damageSources().playerAttack(player), (float) (6.0 * mult));
                Corruption.corrupt(hit.entity(), 20);
            }
            DestructionHelper.destroySphere(level, player, end, 1.2, LevelManager.destructionPower(lvl) * 0.5);
            bigPixels(level, end, 0.5, 10);
            pixels(level, end, 0.8, 30);
        }
        sound(level, player.position(), SoundEvents.WITHER_SHOOT, 0.6F, 2.0F);
        return true;
    }

    // ------------------------------------------------------------------ SALTO GLITCH

    static boolean glitch(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        double range = Math.min(9.0 + lvl * 0.12, 16.0);
        double best = 0;
        for (double d = 0.5; d <= range; d += 0.5) {
            if (!level.noCollision(player, player.getBoundingBox().move(dir.x * d, dir.y * d, dir.z * d))) {
                break;
            }
            best = d;
        }
        if (best < 1.0) {
            player.displayClientMessage(Component.literal("Caminho bloqueado!"), true);
            return false;
        }
        Vec3 from = player.position().add(0, 0.9, 0);
        Vec3 to = from.add(dir.scale(best));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().expandTowards(dir.scale(best)).inflate(1.0),
                e -> e != player && e.isAlive())) {
            e.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
            Corruption.corrupt(e, 20);
        }
        for (double d = 0; d <= best; d += 0.5) {
            Vec3 p = from.add(dir.scale(d));
            pixels(level, p, 0.35, 4);
            if (d % 1.0 == 0) {
                bigPixels(level, p, 0.3, 1);
            }
        }
        pixels(level, from, 0.6, 30);
        pixels(level, to, 0.8, 40);
        bigPixels(level, to, 0.6, 8);
        player.connection.teleport(player.getX() + dir.x * best, player.getY() + dir.y * best, player.getZ() + dir.z * best,
                player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        sound(level, from, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.8F);
        sound(level, to, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.3F);
        return true;
    }

    // ------------------------------------------------------------------ CHUVA DE PIXELS

    static boolean rain(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Hit hit = Targeting.trace(player, 35.0);
        Vec3 center = hit != null ? hit.pos() : player.getEyePosition().add(player.getLookAngle().scale(12.0));
        double radius = Math.min(5.0 + lvl * 0.05, 8.0);
        double power = LevelManager.destructionPower(lvl) * 0.5;
        Set<LivingEntity> stunned = new HashSet<>();
        sound(level, center, SoundEvents.WITHER_SHOOT, 1.0F, 0.6F);
        Scheduler.repeat(level, 0, k -> {
            if (k >= 60 || player.hasDisconnected()) {
                return false;
            }
            for (int i = 0; i < 6; i++) {
                double a = level.random.nextDouble() * 2 * Math.PI;
                double r = Math.sqrt(level.random.nextDouble()) * radius;
                double x = center.x + Math.cos(a) * r;
                double z = center.z + Math.sin(a) * r;
                level.sendParticles(ModParticles.CORRUPT_BIG.get(), x, center.y + 10, z, 0, 0, -1, 0, 0.9);
                level.sendParticles(ModParticles.CORRUPT.get(), x, center.y + 10, z, 0, 0, -1, 0, 0.9);
                level.sendParticles(ModParticles.CORRUPT.get(), x, center.y + 0.3, z, 5, 0.3, 0.2, 0.3, 0.05);
                if (k % 3 == 0) {
                    DestructionHelper.tryDestroy(level, BlockPos.containing(x, center.y, z), player, power);
                }
            }
            if (k % 10 == 0) {
                Effects.ring(level, center.add(0, 0.2, 0), radius, 32, ModParticles.CORRUPT_BIG.get());
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 6.0, radius),
                        e -> e != player && e.isAlive())) {
                    e.hurt(player.damageSources().playerAttack(player), (float) (3.0 * mult));
                    if (stunned.add(e)) {
                        Corruption.corrupt(e, 15);
                    }
                }
            }
            return true;
        });
        return true;
    }

    // ------------------------------------------------------------------ VORTICE CORROMPIDO

    static boolean vortex(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Hit hit = Targeting.trace(player, 30.0);
        Vec3 center = (hit != null ? hit.pos() : player.getEyePosition().add(player.getLookAngle().scale(12.0))).add(0, 1.0, 0);
        double radius = Math.min(6.0 + lvl * 0.05, 9.0);
        final int duration = 50;
        double power = LevelManager.destructionPower(lvl);
        sound(level, center, SoundEvents.WITHER_SHOOT, 1.0F, 0.5F);
        Scheduler.repeat(level, 0, k -> {
            if (player.hasDisconnected()) {
                return false;
            }
            List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                    e -> e != player && e.isAlive() && e.position().distanceTo(center) <= radius);
            if (k >= duration) { // colapso final
                for (LivingEntity e : inside) {
                    e.hurt(player.damageSources().playerAttack(player), (float) (10.0 * mult));
                    Corruption.corrupt(e, stun(lvl));
                }
                DestructionHelper.destroySphere(level, player, center, 3.0, power);
                bigPixels(level, center, radius * 0.4, 40);
                pixels(level, center, radius * 0.6, 150);
                Effects.shockwave(level, center, radius, 40, ModParticles.CORRUPT.get());
                sound(level, center, SoundEvents.GENERIC_EXPLODE, 1.2F, 0.5F);
                sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.5F);
                return false;
            }
            for (LivingEntity e : inside) {
                Vec3 to = center.subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
                if (to.lengthSqr() > 0.25) {
                    e.setDeltaMovement(to.normalize().scale(0.55));
                    e.hurtMarked = true;
                }
                if (k % 10 == 0) {
                    e.hurt(player.damageSources().playerAttack(player), (float) (2.0 * mult));
                }
            }
            double shrink = 1.0 - (double) k / duration;
            Effects.spiral(level, center.add(0, -1.5, 0), Math.max(1.0, radius * shrink), 3.0, 3.0, 20, ModParticles.CORRUPT.get(), k * 0.6);
            Effects.sphere(level, center, 1.2, 12, Effects.BLACK_DUST);
            bigPixels(level, center, 0.6, 2);
            return true;
        });
        return true;
    }

    // ------------------------------------------------------------------ COLAPSO CORROMPIDO

    static boolean collapse(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        double maxR = Math.min(8.0 + lvl * 0.1, 14.0);
        Vec3 center = player.position().add(0, 1.0, 0);
        double power = LevelManager.destructionPower(lvl) * 1.5;
        Set<LivingEntity> hit = new HashSet<>();
        final int steps = 20;
        sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.4F);
        sound(level, center, SoundEvents.WITHER_SHOOT, 1.5F, 0.5F);
        Scheduler.repeat(level, 0, k -> {
            if (player.hasDisconnected()) {
                return false;
            }
            double r = maxR * (k + 1) / steps;
            Effects.sphere(level, center, r, 40, ModParticles.CORRUPT.get());
            Effects.ring(level, center.add(0, -0.8, 0), r, 36, ModParticles.CORRUPT_BIG.get());
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r),
                    e -> e != player && e.isAlive() && e.position().distanceTo(center) <= r)) {
                if (hit.add(e)) {
                    e.hurt(player.damageSources().playerAttack(player), (float) (14.0 * mult));
                    Corruption.corrupt(e, 40);
                    Vec3 push = e.position().subtract(center);
                    if (push.horizontalDistanceSqr() > 1.0E-4) {
                        e.knockback(1.0, -push.x, -push.z);
                    }
                }
            }
            if (k + 1 >= steps) {
                DestructionHelper.destroySphere(level, player, center, maxR * 0.6, power);
                bigPixels(level, center, maxR * 0.4, 60);
                pixels(level, center, maxR * 0.6, 200);
                sound(level, center, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.5F);
                return false;
            }
            return true;
        });
        return true;
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
