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
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Iterator;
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
        if (now - d.getHoldTick() > 2 || since < 8 || since > 100 || d.getEnergy() < 0.12F) {
            return;
        }
        d.setEnergy(d.getEnergy() - 0.12F); // quase nao gasta Pulse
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
                    if (i % 2 == 0) {
                        level.sendParticles(ModParticles.BLUE_FIRE.get(), p.x, p.y, p.z, 1, 0.06, 0.06, 0.06, 0.0);
                    }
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
            level.sendParticles(ModParticles.BLUE_FIRE_BIG.get(), back.x, back.y - 0.6, back.z, 0, -look.x, -look.y, -look.z, 0.25);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, back.x, back.y - 0.6, back.z, 0, -look.x, -look.y, -look.z, 0.4);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y - 0.5, back.z, 3, 0.2, 0.2, 0.2, 0.05);
            DestructionHelper.tryDestroy(level, BlockPos.containing(c.add(look.scale(1.5))), player, power);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(1.0),
                    e -> e != player && e.isAlive())) {
                // o chute acertou
                PlayerClassData kd = ClassManager.getData(player);
                boolean zb = kd != null && ZeroBreaker.roll(player, kd);
                e.hurt(player.damageSources().playerAttack(player), (float) (10.0 * mult * (zb ? 3.0 * ZeroBreaker.powerMultiplier(player) : 1.0)));
                if (kd != null) {
                    if (zb) {
                        ZeroBreaker.trigger(player, e, kd);
                    } else {
                        ZeroBreaker.onPunchLanded(kd);
                    }
                }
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
                Effects.burst(level, at, ModParticles.BLUE_FIRE_BIG.get(), 12, 0.8, 0.2);
                Effects.burst(level, at, ParticleTypes.SOUL_FIRE_FLAME, 30, 0.8, 0.3);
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
            Vec3 center = player.position().add(0, 1.0, 0);
            for (Projectile pr : level.getEntitiesOfClass(Projectile.class, new AABB(center, center).inflate(3.8),
                    x -> x.getOwner() != player && !x.getPersistentData().getBoolean("colors_reflected"))) {
                Vec3 away = pr.position().subtract(center);
                if (away.lengthSqr() < 1.0E-4) {
                    continue;
                }
                away = away.normalize(); // rebate para longe, em qualquer direcao
                double speed = Math.max(pr.getDeltaMovement().length(), 0.8) * 1.1;
                pr.setOwner(player);
                pr.setDeltaMovement(away.scale(speed));
                if (pr instanceof AbstractHurtingProjectile) {
                    AbstractHurtingProjectile hp = (AbstractHurtingProjectile) pr;
                    hp.xPower = away.x * 0.1;
                    hp.yPower = away.y * 0.1;
                    hp.zPower = away.z * 0.1;
                }
                pr.hurtMarked = true;
                pr.getPersistentData().putBoolean("colors_reflected", true);
                level.sendParticles(ParticleTypes.END_ROD, pr.getX(), pr.getY(), pr.getZ(), 8, 0.2, 0.2, 0.2, 0.1);
                level.sendParticles(Effects.CYAN_DUST, pr.getX(), pr.getY(), pr.getZ(), 10, 0.3, 0.3, 0.3, 0.0);
                sound(level, pr.position(), SoundEvents.SHIELD_BLOCK, 0.8F, 1.8F);
            }
            if (k % 2 == 0) {
                Vec3 c = player.position().add(0, 1.0, 0);
                Effects.sphere(level, c, 1.5, 14, Effects.CYAN_DUST);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 3, 1.0, 0.8, 1.0, 0.01);
                if (k % 6 == 0) {
                    Effects.sphere(level, c, 1.6, 6, ParticleTypes.END_ROD);
                }
            }
            return true;
        });
        return true;
    }

    // ------------------------------------------------------------------ CANHAO DE PULSO

    /** Carrega por 1,2s e lanca uma esfera gigante: quem ela toca e arrastado junto ate ela bater em algo e explodir. */
    static boolean cannon(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        final int charge = 24;
        double power = LevelManager.destructionPower(lvl) * 0.5;
        Vec3[] st = new Vec3[2];
        Set<LivingEntity> dragged = new HashSet<>();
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
                level.sendParticles(ModParticles.BLUE_FIRE.get(), p.x, p.y, p.z, 2, s * 0.6, s * 0.6, s * 0.6, 0.02);
                return true;
            }
            if (k == charge) { // lanca
                st[0] = player.getEyePosition().add(player.getLookAngle().scale(1.6)).add(0, -0.3, 0);
                st[1] = player.getLookAngle().scale(1.1);
                sound(level, player.position(), SoundEvents.GENERIC_EXPLODE, 1.0F, 1.8F);
                sound(level, player.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2F, 0.7F);
            }
            int age = k - charge;
            Vec3 pos = st[0];
            Vec3 vel = st[1];
            Vec3 next = pos.add(vel);
            BlockHitResult bh = level.clip(new ClipContext(pos, next.add(vel.normalize().scale(1.2)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (bh.getType() != HitResult.Type.MISS || age > 45) {
                cannonExplosion(level, player, bh.getType() != HitResult.Type.MISS ? bh.getLocation() : pos, mult, lvl);
                return false;
            }
            st[0] = next;
            pos = next;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(2.2),
                    e -> e != player && e.isAlive())) {
                dragged.add(e);
            }
            Iterator<LivingEntity> it = dragged.iterator();
            while (it.hasNext()) {
                LivingEntity e = it.next();
                if (!e.isAlive()) {
                    it.remove();
                    continue;
                }
                Vec3 pull = pos.subtract(e.position().add(0, e.getBbHeight() * 0.5, 0)).scale(0.35);
                e.setDeltaMovement(vel.add(pull)); // vai junto com a esfera
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (age % 5 == 0) {
                    e.invulnerableTime = 0;
                    e.hurt(player.damageSources().playerAttack(player), (float) (4.0 * mult));
                }
            }
            if (age % 2 == 0) {
                DestructionHelper.destroySphere(level, player, pos, 1.3, power);
            }
            Effects.sphere(level, pos, 1.3, 14, Effects.CYAN_DUST);
            level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 3, 0.8, 0.8, 0.8, 0.02);
            level.sendParticles(ModParticles.SPARK.get(), pos.x, pos.y, pos.z, 1, 0.9, 0.9, 0.9, 0.0);
            level.sendParticles(ModParticles.BLUE_FIRE_BIG.get(), pos.x, pos.y, pos.z, 2, 0.8, 0.8, 0.8, 0.03);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 4, 0.9, 0.9, 0.9, 0.03);
            if (age % 3 == 0) {
                Effects.lightning(level, pos, pos.add((level.random.nextDouble() - 0.5) * 4, (level.random.nextDouble() - 0.5) * 4,
                        (level.random.nextDouble() - 0.5) * 4), 0.5);
            }
            return true;
        });
        return true;
    }

    /** Explosao enorme: esferas e ondas de choque ciano, coluna de energia, raios em estrela e muito brilho. */
    private static void cannonExplosion(ServerLevel level, ServerPlayer player, Vec3 at, double mult, int lvl) {
        double radius = Math.min(5.0 + lvl * 0.08, 9.0);
        double power = LevelManager.destructionPower(lvl) * 2.5 + 2.0;
        DestructionHelper.destroySphere(level, player, at, radius * 0.85, power);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> e != player && e.isAlive())) {
            double dist = e.position().distanceTo(at);
            if (dist > radius) {
                continue;
            }
            e.hurt(player.damageSources().playerAttack(player), (float) (25.0 * mult * (1.0 - 0.5 * dist / radius)));
            Vec3 push = e.position().subtract(at);
            if (push.horizontalDistanceSqr() > 1.0E-4) {
                e.knockback(1.4, -push.x, -push.z);
            }
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
            e.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x + 1.5, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x - 1.5, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 3; i++) {
            level.sendParticles(ParticleTypes.FLASH, at.x, at.y + i * 0.5, at.z, 1, 0, 0, 0, 0);
        }
        Effects.sphere(level, at, radius * 0.5, 40, Effects.CYAN_DUST);
        Effects.sphere(level, at, radius * 0.8, 60, Effects.CYAN_DUST);
        Effects.sphere(level, at, radius, 60, ParticleTypes.END_ROD);
        Effects.shockwave(level, at.add(0, 0.3, 0), radius, 48, Effects.CYAN_DUST);
        Effects.shockwave(level, at.add(0, 0.6, 0), radius * 1.4, 60, ParticleTypes.END_ROD);
        Effects.ring(level, at.add(0, 0.2, 0), radius, 48, ModParticles.SPARK.get());
        for (double h = 0; h <= radius * 2; h += 0.8) { // coluna de energia
            level.sendParticles(Effects.CYAN_DUST, at.x, at.y + h, at.z, 4, 0.5, 0.1, 0.5, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + h, at.z, 1, 0.3, 0.1, 0.3, 0.02);
        }
        for (int i = 0; i < 10; i++) { // raios em estrela
            double a = 2 * Math.PI * i / 10;
            Effects.lightning(level, at, at.add(Math.cos(a) * radius, level.random.nextDouble() * 2, Math.sin(a) * radius), 0.8);
        }
        Effects.burst(level, at, ModParticles.SPARK.get(), 20, radius * 0.5, 0.0);
        Effects.burst(level, at, ModParticles.BLUE_FIRE_BIG.get(), (int) (20 + radius * 4), radius * 0.6, 0.15);
        Effects.burst(level, at, ParticleTypes.SOUL_FIRE_FLAME, (int) (40 + radius * 6), radius * 0.6, 0.2);
        Effects.burst(level, at, ParticleTypes.ELECTRIC_SPARK, 80, radius * 0.5, 0.4);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.8F);
        sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5F, 1.4F);
        sound(level, at, SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.7F);
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Voo do Jet Human: aperte pulo duas vezes para voar (propulsores de fogo azul). Gasta um pouquinho de Pulse. */
    public static void updateFlight(ServerPlayer player, PlayerClassData d) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        Abilities ab = player.getAbilities();
        boolean want = d.getPlayerClass() == PlayerClass.JET_HUMAN && d.getEnergy() > 0.5F;
        if (want) {
            if (!ab.mayfly) {
                ab.mayfly = true;
                ab.setFlyingSpeed(0.06F);
                player.onUpdateAbilities();
            }
            d.setJetFly(true);
        } else if (d.isJetFly()) {
            ab.mayfly = false;
            ab.flying = false;
            ab.setFlyingSpeed(0.05F);
            player.onUpdateAbilities();
            d.setJetFly(false);
        }
        if (want && ab.flying) {
            d.setEnergy(Math.max(0.0F, d.getEnergy() - 0.04F));
            player.fallDistance = 0;
            if (player.tickCount % 2 == 0) {
                ServerLevel level = player.serverLevel();
                level.sendParticles(ModParticles.BLUE_FIRE.get(), player.getX(), player.getY() + 0.1, player.getZ(), 2, 0.2, 0.05, 0.2, 0.02);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.1, player.getZ(), 2, 0.2, 0.05, 0.2, 0.03);
            }
        }
    }
}
