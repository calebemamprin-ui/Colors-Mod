package com.colors.combat;

import com.colors.ColorsMod;
import com.colors.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Esferas d'Agua teleguiadas. Nao sao entidades: o servidor guarda uma lista de esferas
 * e move cada uma todo tick, perseguindo o alvo. O visual sao particulas proprias do mod.
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class WaterOrbs {
    private static final int MAX_AGE = 90;       // 4,5 segundos
    private static final double MAX_SPEED = 1.0;
    private static final double TURN = 0.18;     // quanto ela vira em direcao ao alvo por tick

    private static final List<Orb> ORBS = new ArrayList<>();

    private static class Orb {
        final ServerLevel level;
        final UUID owner;
        Vec3 pos;
        Vec3 vel;
        LivingEntity target;
        final float damage;
        final double splash;
        final double power;
        int age = 0;

        Orb(ServerLevel level, UUID owner, Vec3 pos, Vec3 vel, LivingEntity target,
            float damage, double splash, double power) {
            this.level = level;
            this.owner = owner;
            this.pos = pos;
            this.vel = vel;
            this.target = target;
            this.damage = damage;
            this.splash = splash;
            this.power = power;
        }
    }

    private static boolean isValidTarget(LivingEntity e, ServerPlayer owner) {
        if (e == owner || !e.isAlive() || e instanceof Player || !e.attackable()) {
            return false;
        }
        return !(e instanceof TamableAnimal && ((TamableAnimal) e).isTame());
    }

    public static void launch(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        int count = Math.min(3 + lvl / 20, 6);
        double seek = Math.min(24.0 + lvl * 0.3, 40.0);
        double splash = Math.min(1.0 + lvl * 0.03, 2.5);
        double power = com.colors.LevelManager.destructionPower(lvl) * 0.25;

        // Inimigos primeiro (do mais perto para o mais longe)
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(seek), e -> isValidTarget(e, player));
        candidates.sort(Comparator.comparingInt((LivingEntity e) -> e instanceof Enemy ? 0 : 1)
                .thenComparingDouble(e -> e.distanceToSqr(player)));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3[] b = Effects.basis(look);
        for (int i = 0; i < count; i++) {
            double spread = i - (count - 1) / 2.0;
            Vec3 pos = eye.add(look.scale(0.8)).add(b[0].scale(spread * 0.45)).add(0, -0.1, 0);
            Vec3 vel = look.scale(0.4).add(b[0].scale(spread * 0.22)).add(b[1].scale(0.12));
            LivingEntity target = candidates.isEmpty() ? null : candidates.get(i % candidates.size());
            ORBS.add(new Orb(level, player.getUUID(), pos, vel, target, (float) (6.0 * mult), splash, power));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8F, 1.5F);
        Effects.burst(level, eye.add(look.scale(0.8)), ModParticles.WATER_BLOB.get(), 15, 0.4, 0.05);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel) || ORBS.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        Iterator<Orb> it = ORBS.iterator();
        while (it.hasNext()) {
            Orb o = it.next();
            if (o.level != level) {
                continue;
            }
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(o.owner);
            if (owner == null || ++o.age > MAX_AGE) {
                if (owner != null) {
                    Effects.burst(level, o.pos, ModParticles.WATER_BLOB.get(), 12, 0.3, 0.05);
                }
                it.remove();
                continue;
            }

            // Procura outro alvo se o atual morreu
            if (o.target == null || !o.target.isAlive() || o.target.level() != level) {
                LivingEntity best = null;
                double bestDist = Double.MAX_VALUE;
                List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(o.pos, o.pos).inflate(16.0), e -> isValidTarget(e, owner));
                for (LivingEntity e : near) {
                    double d = e.position().distanceToSqr(o.pos);
                    if (d < bestDist) {
                        best = e;
                        bestDist = d;
                    }
                }
                o.target = best;
            }

            // Persegue o alvo (vira aos poucos) ou segue em frente
            if (o.target != null && o.age > 2) {
                Vec3 targetPos = o.target.position().add(0, o.target.getBbHeight() * 0.5, 0);
                Vec3 desired = targetPos.subtract(o.pos);
                if (desired.lengthSqr() > 1.0E-4) {
                    o.vel = o.vel.scale(1.0 - TURN).add(desired.normalize().scale(MAX_SPEED * TURN));
                }
            }
            double speed = o.vel.length();
            if (speed > MAX_SPEED) {
                o.vel = o.vel.scale(MAX_SPEED / speed);
            } else if (speed < 0.5) {
                o.vel = o.vel.scale(1.05);
            }

            // Movimento e colisoes
            Vec3 next = o.pos.add(o.vel);
            BlockHitResult blockHit = level.clip(new ClipContext(o.pos, next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, owner));
            LivingEntity hitEntity = null;
            List<LivingEntity> sweep = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(o.pos, next).inflate(0.5), e -> e != owner && isValidTarget(e, owner));
            for (LivingEntity e : sweep) {
                if (e.getBoundingBox().inflate(0.3).clip(o.pos, next).isPresent()
                        || e.getBoundingBox().inflate(0.3).contains(next)) {
                    hitEntity = e;
                    break;
                }
            }
            if (hitEntity != null || blockHit.getType() != HitResult.Type.MISS) {
                Vec3 at = hitEntity != null
                        ? hitEntity.position().add(0, hitEntity.getBbHeight() * 0.5, 0)
                        : blockHit.getLocation();
                detonate(level, owner, o, at, hitEntity);
                it.remove();
                continue;
            }
            o.pos = next;

            // Visual: nucleo brilhante + rastro de gotas
            level.sendParticles(ModParticles.WATER_ORB.get(), o.pos.x, o.pos.y, o.pos.z, 1, 0, 0, 0, 0.0);
            level.sendParticles(ModParticles.WATER_BLOB.get(), o.pos.x, o.pos.y, o.pos.z, 2, 0.1, 0.1, 0.1, 0.02);
            if (o.age % 3 == 0) {
                level.sendParticles(ParticleTypes.BUBBLE, o.pos.x, o.pos.y, o.pos.z, 1, 0.1, 0.1, 0.1, 0.0);
            }
        }
    }

    private static void detonate(ServerLevel level, ServerPlayer owner, Orb orb, Vec3 at, LivingEntity direct) {
        if (direct != null) {
            direct.hurt(owner.damageSources().playerAttack(owner), orb.damage);
            direct.clearFire();
            direct.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            if (orb.vel.lengthSqr() > 1.0E-4) {
                direct.setDeltaMovement(direct.getDeltaMovement().add(orb.vel.normalize().scale(0.5)));
                direct.hurtMarked = true;
            }
        }
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(orb.splash), e -> e != direct && isValidTarget(e, owner));
        for (LivingEntity e : near) {
            e.hurt(owner.damageSources().playerAttack(owner), orb.damage * 0.5F);
            e.clearFire();
        }
        DestructionHelper.destroySphere(level, owner, at, orb.splash, orb.power);
        Effects.waterImpact(level, at, orb.splash);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ORBS.clear();
    }
}
