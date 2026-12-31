package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import com.colors.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Habilidades do Jet Human (ciborgue): lasers, esferas, chute propulsor, barreira, misseis e canhao de pulso. */
public class JetAbilities {

    // ------------------------------------------------------------------ LASER (+ segurar)

    public static void hold(ServerPlayer player, int slot) {
        PlayerClassData d = ClassManager.getData(player);
        if (d != null) {
            d.setHoldSlot(slot);
            d.setHoldTick(player.level().getGameTime());
        }
    }

    static boolean laser(ServerPlayer player, PlayerClassData d, long now, double mult, int lvl) {
        d.setLaserStart(now);
        fireLaser(player, 7.0 * mult, lvl, true, true);
        return true;
    }

    /** Depois de segurar a tecla por 0,4s o laser vira um feixe continuo (gasta Pulse todo tick, ate 5s). */
    public static void tickChannel(ServerPlayer player, PlayerClassData d) {
        if (d.getPlayerClass() != PlayerClass.JET_HUMAN || d.getHoldSlot() != 0 || !ClassManager.isCombatMode(player)) {
            return;
        }
        long now = player.level().getGameTime();
        long since = now - d.getLaserStart();
        if (now - d.getHoldTick() > 2 || since < 8 || since > 100 || d.getEnergy() < 1.2F) {
            return;
        }
        d.setEnergy(d.getEnergy() - 1.2F);
        fireLaser(player, 1.3 * LevelManager.powerMultiplier(d.getLevel()), d.getLevel(), false, now % 2 == 0);
    }

    /** Feixe que atravessa os inimigos e para no primeiro bloco. */
    private static void fireLaser(ServerPlayer player, double damage, int lvl, boolean full, boolean visual) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = Math.min(35.0 + lvl * 0.3, 55.0);
        BlockHitResult bh = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        double len = bh.getType() == HitResult.Type.MISS ? range : bh.getLocation().distanceTo(eye);
        Vec3 end = eye.add(look.scale(len));

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2.0),
                e -> e != player && e.isAlive())) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double along = rel.dot(look);
            if (along < 0 || along > len || rel.subtract(look.scale(along)).length() > 0.6 + e.getBbWidth() / 2.0) {
                continue;
            }
            if (!full) {
                e.invulnerableTime = 0;
            }
            e.hurt(player.damageSources().playerAttack(player), (float) damage);
        }
        if (full || visual) {
            Vec3 start = eye.add(0, -0.25, 0).add(look.scale(0.8));
            Vec3 dir = end.subtract(start);
            double dl = dir.length();
            if (dl > 0.5) {
                Vec3 step = dir.normalize().scale(0.8);
                for (int i = 0; i <= (int) (dl / 0.8); i++) {
                    Vec3 p = start.add(step.scale(i));
                    level.sendParticles(Effects.CYAN_DUST, p.x, p.y, p.z, full ? 2 : 1, 0.04, 0.04, 0.04, 0.0);
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                    if (i % 4 == 0) {
                        level.sendParticles(ModParticles.SPARK.get(), p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                    }
                }
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 6, 0.2, 0.2, 0.2, 0.15);
        }
        if (full || level.getGameTime() % 4 == 0) {
            DestructionHelper.destroySphere(level, player, end, full ? 1.3 : 0.9, LevelManager.destructionPower(lvl) * 0.6);
        }
        if (full) {
            sound(level, player.position(), SoundEvents.FIREWORK_ROCKET_BLAST, 0.9F, 2.0F);
            sound(level, player.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 2.0F);
        }
    }

    // ------------------------------------------------------------------ ESFERAS E MISSEIS

    static boolean orbs(ServerPlayer player, double mult, int lvl) {
        EnergyShots.launch(player, mult, lvl, false);
        return true;
    }

    static boolean missiles(ServerPlayer player, double mult, int lvl) {
        EnergyShots.launch(player, mult, lvl, true);
        return true;
    }

    // ------------------------------------------------------------------ CHUTE PROPULSOR

    /** Dash com propulsores para onde a camera aponta; se bater em alguem, o chute explode. */
    static boolean kick(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        double power = LevelManager.destructionPower(lvl) * 0.8;
        sound(level, player.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 1.2F);
        Scheduler.repeat(level, 0, k -> {
            if (k >= 10 || player.hasDisconnected() || !player.isAlive()) {
                return false;
            }
            player.setDeltaMovement(look.scale(2.0));
            player.hurtMarked = true;
            player.fallDistance = 0;
            Vec3 c = player.position().add(0, 1.0, 0);
            Vec3 back = c.subtract(look.scale(0.8));
            level.sendParticles(Effects.CYAN_DUST, back.x, back.y - 0.5, back.z, 4, 0.2, 0.3, 0.2, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, back.x, back.y - 0.8, back.z, 0, -look.x, -look.y, -look.z, 0.3);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y - 0.5, back.z, 3, 0.2, 0.2, 0.2, 0.05);
            DestructionHelper.tryDestroy(level, BlockPos.containing(c.add(look.scale(1.5))), player, power);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(1.0),
                    e -> e != player && e.isAlive())) {
                // o chute acertou
                e.hurt(player.damageSources().playerAttack(player), (float) (10.0 * mult));
                e.setDeltaMovement(look.x * 2.2, 0.6, look.z * 2.2);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                Vec3 at = e.position().add(0, e.getBbHeight() * 0.5, 0);
                level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                Effects.shockwave(level, at, 3.0, 30, Effects.CYAN_DUST);
                Effects.ring(level, at, 1.5, 20, ParticleTypes.END_ROD);
                Effects.burst(level, at, ParticleTypes.ELECTRIC_SPARK, 40, 0.6, 0.4);
                Effects.burst(level, at, ModParticles.SPARK.get(), 15, 0.8, 0.0);
                DestructionHelper.destroySphere(level, player, at, 2.5, power);
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 1.2F, 1.3F);
                sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.8F);
                player.setDeltaMovement(look.scale(-0.4).add(0, 0.3, 0)); // recuo
                player.hurtMarked = true;
                return false;
            }
            return true;
        });
        return true;
    }

    // ------------------------------------------------------------------ BARREIRA

    static boolean barrier(ServerPlayer player, int lvl) {
        ServerLevel level = player.serverLevel();
        int duration = Math.min(100 + lvl * 2, 240);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 2)); // -60% de dano
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, Math.min(1 + lvl / 20, 4)));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(3.0),
                e -> e != player && e.isAlive())) {
            e.knockback(0.7, player.getX() - e.getX(), player.getZ() - e.getZ());
        }
        Effects.shockwave(level, player.position().add(0, 0.3, 0), 3.0, 24, Effects.CYAN_DUST);
        sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 1.0F, 1.8F);
        Scheduler.repeat(level, 0, k -> {
            if (k >= duration || player.hasDisconnected()) {
                return false;
            }
            if (k % 2 == 0) {
                Vec3 c = player.position().add(0, 1.0, 0);
                Effects.sphere(level, c, 1.5, 14, Effects.CYAN_DUST);
                if (k % 6 == 0) {
                    Effects.sphere(level, c, 1.6, 6, ParticleTypes.END_ROD);
                }
            }
            return true;
        });
        return true;
    }

    // ------------------------------------------------------------------ CANHAO DE PULSO

    /** Carrega por 1,2s (esfera de energia crescendo) e dispara um feixe enorme que destroi muito. */
    static boolean cannon(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        final int charge = 24;
        double range = Math.min(40.0 + lvl * 0.3, 60.0);
        double width = Math.min(1.6 + lvl * 0.03, 3.0);
        double power = LevelManager.destructionPower(lvl) * 2.0 + 2.0;
        sound(level, player.position(), SoundEvents.BEACON_POWER_SELECT, 1.5F, 0.6F);
        Scheduler.repeat(level, 0, k -> {
            if (player.hasDisconnected() || !player.isAlive()) {
                return false;
            }
            if (k < charge) {
                Vec3 p = player.getEyePosition().add(player.getLookAngle().scale(1.6)).add(0, -0.3, 0);
                double s = 0.3 + 0.9 * k / charge;
                Effects.sphere(level, p, s, 10 + k, Effects.CYAN_DUST);
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, s * 0.5, s * 0.5, s * 0.5, 0.05);
                return true;
            }
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            BlockHitResult bh = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            double len = bh.getType() == HitResult.Type.MISS ? range : bh.getLocation().distanceTo(eye) + 2.0;
            Vec3 end = eye.add(look.scale(len));
            Set<LivingEntity> hit = new HashSet<>();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(width + 2.0),
                    e -> e != player && e.isAlive())) {
                Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
                double along = rel.dot(look);
                if (along < 0 || along > len || rel.subtract(look.scale(along)).length() > width + e.getBbWidth() / 2.0 || !hit.add(e)) {
                    continue;
                }
                e.hurt(player.damageSources().playerAttack(player), (float) (22.0 * mult));
                e.setDeltaMovement(look.x * 1.5, 0.5, look.z * 1.5);
                e.hurtMarked = true;
            }
            for (double d = 2.0; d <= len; d += 2.0) {
                DestructionHelper.destroySphere(level, player, eye.add(look.scale(d)), width * 0.9, power);
            }
            Vec3 start = eye.add(0, -0.3, 0).add(look.scale(1.0));
            for (double d = 0; d <= len; d += 0.7) {
                Vec3 p = start.add(look.scale(d));
                level.sendParticles(Effects.CYAN_DUST, p.x, p.y, p.z, 3, width * 0.4, width * 0.4, width * 0.4, 0.0);
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, width * 0.3, width * 0.3, width * 0.3, 0.02);
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, end.x, end.y, end.z, 1, 0, 0, 0, 0);
            sound(level, player.position(), SoundEvents.GENERIC_EXPLODE, 1.5F, 1.4F);
            sound(level, player.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0F, 1.5F);
            player.setDeltaMovement(look.scale(-0.6));
            player.hurtMarked = true;
            return false;
        });
        return true;
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
