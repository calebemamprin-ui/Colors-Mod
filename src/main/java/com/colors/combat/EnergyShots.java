package com.colors.combat;

import com.colors.ColorsMod;
import com.colors.LevelManager;
import com.colors.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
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

/** Esferas de Energia e Misseis Teleguiados do Jet Human (mesma ideia das esferas d'agua: alvo = ultimo atacado). */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class EnergyShots {
    private static final int MAX_AGE = 100;
    private static final List<Shot> SHOTS = new ArrayList<>();

    private static class Shot {
        final ServerLevel level;
        final UUID owner;
        Vec3 pos;
        Vec3 vel;
        LivingEntity target;
        final float damage;
        final double splash, power, turn, maxSpeed;
        final boolean missile;
        int age = 0;

        Shot(ServerLevel level, UUID owner, Vec3 pos, Vec3 vel, LivingEntity target, float damage, double splash,
             double power, double turn, double maxSpeed, boolean missile) {
            this.level = level;
            this.owner = owner;
            this.pos = pos;
            this.vel = vel;
            this.target = target;
            this.damage = damage;
            this.splash = splash;
            this.power = power;
            this.turn = turn;
            this.maxSpeed = maxSpeed;
            this.missile = missile;
        }
    }

    public static void launch(ServerPlayer player, double mult, int lvl, boolean missile) {
        ServerLevel level = player.serverLevel();
        int count = missile ? Math.min(5 + lvl / 20, 9) : Math.min(3 + lvl / 20, 6);
        double seek = Math.min(26.0 + lvl * 0.3, 42.0);
        double splash = (missile ? 2.0 : 1.2) + Math.min(lvl * 0.02, 1.0);
        double power = LevelManager.destructionPower(lvl) * (missile ? 0.5 : 0.3);
        LivingEntity priority = WaterOrbs.priorityTarget(level, player, seek * 1.5);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(seek), e -> WaterOrbs.isValidTarget(e, player));
        candidates.sort(Comparator.comparingInt((LivingEntity e) -> e instanceof Enemy ? 0 : e instanceof Player ? 1 : 2)
                .thenComparingDouble(e -> e.distanceToSqr(player)));
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3[] b = Effects.basis(look);
        for (int i = 0; i < count; i++) {
            double spread = i - (count - 1) / 2.0;
            Vec3 pos = eye.add(look.scale(0.8)).add(b[0].scale(spread * (missile ? 0.35 : 0.45))).add(0, -0.1, 0);
            Vec3 vel = missile ? new Vec3(0, 0.55, 0).add(b[0].scale(spread * 0.3)).add(look.scale(0.25))
                    : look.scale(0.45).add(b[0].scale(spread * 0.22)).add(b[1].scale(0.12));
            LivingEntity target = priority != null ? priority : (candidates.isEmpty() ? null : candidates.get(i % candidates.size()));
            SHOTS.add(new Shot(level, player.getUUID(), pos, vel, target, (float) ((missile ? 8.0 : 6.0) * mult), splash, power,
                    missile ? 0.22 : 0.12, missile ? 1.25 : 1.0, missile));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                missile ? SoundEvents.FIREWORK_ROCKET_LAUNCH : SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.6F);
        Effects.burst(level, eye.add(look.scale(0.8)), ParticleTypes.END_ROD, 12, 0.4, 0.05);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel) || SHOTS.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        Iterator<Shot> it = SHOTS.iterator();
        while (it.hasNext()) {
            Shot s = it.next();
            if (s.level != level) {
                continue;
            }
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(s.owner);
            if (owner == null || ++s.age > MAX_AGE) {
                it.remove();
                continue;
            }
            if (s.target == null || !s.target.isAlive() || s.target.level() != level) {
                LivingEntity best = WaterOrbs.priorityTarget(level, owner, 48.0);
                if (best == null) {
                    double bd = Double.MAX_VALUE;
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(s.pos, s.pos).inflate(16.0),
                            e -> WaterOrbs.isValidTarget(e, owner))) {
                        double d = e.position().distanceToSqr(s.pos);
                        if (d < bd) {
                            best = e;
                            bd = d;
                        }
                    }
                }
                s.target = best;
            }
            if (s.target != null && s.age > (s.missile ? 6 : 2)) {
                Vec3 desired = s.target.position().add(0, s.target.getBbHeight() * 0.5, 0).subtract(s.pos);
                if (desired.lengthSqr() > 1.0E-4) {
                    s.vel = s.vel.scale(1.0 - s.turn).add(desired.normalize().scale(s.maxSpeed * s.turn));
                }
            }
            double speed = s.vel.length();
            if (speed > s.maxSpeed) {
                s.vel = s.vel.scale(s.maxSpeed / speed);
            } else if (speed < 0.5) {
                s.vel = s.vel.scale(1.08);
            }

            Vec3 next = s.pos.add(s.vel);
            BlockHitResult bh = level.clip(new ClipContext(s.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            LivingEntity hitEntity = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(s.pos, next).inflate(0.5),
                    e -> e != owner && e.isAlive() && (s.target != null ? e == s.target : WaterOrbs.isValidTarget(e, owner)))) {
                if (e.getBoundingBox().inflate(0.3).clip(s.pos, next).isPresent() || e.getBoundingBox().inflate(0.3).contains(next)) {
                    hitEntity = e;
                    break;
                }
            }
            if (hitEntity != null || bh.getType() != HitResult.Type.MISS) {
                Vec3 at = hitEntity != null ? hitEntity.position().add(0, hitEntity.getBbHeight() * 0.5, 0) : bh.getLocation();
                detonate(level, owner, s, at, hitEntity);
                it.remove();
                continue;
            }
            s.pos = next;
            level.sendParticles(Effects.CYAN_DUST, s.pos.x, s.pos.y, s.pos.z, 2, 0.08, 0.08, 0.08, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, s.pos.x, s.pos.y, s.pos.z, 1, 0.05, 0.05, 0.05, 0.0);
            level.sendParticles(ModParticles.BLUE_FIRE.get(), s.pos.x, s.pos.y, s.pos.z, 1, 0.08, 0.08, 0.08, 0.01);
            if (s.age % 2 == 0) {
                level.sendParticles(ModParticles.SPARK.get(), s.pos.x, s.pos.y, s.pos.z, 1, 0.1, 0.1, 0.1, 0.0);
            }
            if (s.missile) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, s.pos.x, s.pos.y, s.pos.z, 2, 0.05, 0.05, 0.05, 0.01);
            }
        }
    }

    private static void detonate(ServerLevel level, ServerPlayer owner, Shot s, Vec3 at, LivingEntity direct) {
        if (direct != null) {
            direct.hurt(owner.damageSources().playerAttack(owner), s.damage);
            direct.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1));
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(s.splash),
                e -> e != direct && WaterOrbs.isValidTarget(e, owner))) {
            e.hurt(owner.damageSources().playerAttack(owner), s.damage * 0.5F);
        }
        DestructionHelper.destroySphere(level, owner, at, s.splash, s.power);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        Effects.burst(level, at, Effects.CYAN_DUST, (int) (20 + s.splash * 8), s.splash * 0.5, 0.1);
        Effects.burst(level, at, ParticleTypes.END_ROD, 12, s.splash * 0.4, 0.15);
        Effects.burst(level, at, ModParticles.BLUE_FIRE_BIG.get(), (int) (4 + s.splash * 2), s.splash * 0.4, 0.08);
        Effects.burst(level, at, ParticleTypes.SOUL_FIRE_FLAME, (int) (10 + s.splash * 4), s.splash * 0.5, 0.15);
        Effects.burst(level, at, ParticleTypes.ELECTRIC_SPARK, 15, s.splash * 0.4, 0.2);
        Effects.burst(level, at, ModParticles.SPARK.get(), 5, s.splash * 0.4, 0.0);
        Effects.shockwave(level, at.add(0, 0.2, 0), s.splash, 20, Effects.CYAN_DUST);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SHOTS.clear();
    }
}
