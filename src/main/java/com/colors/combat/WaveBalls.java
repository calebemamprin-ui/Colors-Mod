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
import net.minecraft.world.entity.TamableAnimal;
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
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Onda de Mare: grandes bolas de agua lancadas para onde o Blue olha (sem perseguir ninguem).
 * Nao somem ao acertar: arrastam quem estiver no caminho, quebram um pouco do bloco em que batem e quicam.
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class WaveBalls {
    private static final int MAX_AGE = 110;
    private static final int MAX_BOUNCES = 5;
    private static final List<Ball> BALLS = new ArrayList<>();

    private static class Ball {
        final ServerLevel level;
        final UUID owner;
        Vec3 pos;
        Vec3 vel;
        final double radius;
        final float damage;
        final double power;
        int age = 0;
        int bounces = 0;
        final Map<UUID, Integer> hitAt = new HashMap<>();

        Ball(ServerLevel level, UUID owner, Vec3 pos, Vec3 vel, double radius, float damage, double power) {
            this.level = level;
            this.owner = owner;
            this.pos = pos;
            this.vel = vel;
            this.radius = radius;
            this.damage = damage;
            this.power = power;
        }
    }

    public static void launch(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        int count = Math.min(3 + lvl / 25, 5);
        double radius = Math.min(1.2 + lvl * 0.015, 2.0);
        double power = LevelManager.destructionPower(lvl) * 0.6;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 right = Effects.basis(look)[0];
        for (int i = 0; i < count; i++) {
            double spread = i - (count - 1) / 2.0;
            Vec3 dir = look.add(right.scale(spread * 0.12)).normalize();
            Vec3 pos = eye.add(look.scale(1.5)).add(right.scale(spread * 0.9)).add(0, -0.4, 0);
            BALLS.add(new Ball(level, player.getUUID(), pos, dir.scale(0.85), radius, (float) (8.0 * mult), power));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_SPLASH,
                SoundSource.PLAYERS, 1.6F, 0.6F);
        Effects.burst(level, eye.add(look.scale(1.5)), ModParticles.WATER_WAVE.get(), 10, 0.8, 0.05);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel) || BALLS.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        Iterator<Ball> it = BALLS.iterator();
        while (it.hasNext()) {
            Ball b = it.next();
            if (b.level != level) {
                continue;
            }
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(b.owner);
            if (owner == null || ++b.age > MAX_AGE) {
                if (owner != null) {
                    Effects.waterImpact(level, b.pos, b.radius);
                }
                it.remove();
                continue;
            }
            b.vel = b.vel.add(0, -0.03, 0);
            Vec3 next = b.pos.add(b.vel);
            BlockHitResult bh = level.clip(new ClipContext(b.pos, next.add(b.vel.normalize().scale(b.radius * 0.6)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (bh.getType() != HitResult.Type.MISS) {
                // bateu em um bloco: quebra um pouco, apaga lava/fogo e quica para outro lugar
                Vec3 n = new Vec3(bh.getDirection().getStepX(), bh.getDirection().getStepY(), bh.getDirection().getStepZ());
                DestructionHelper.destroySphere(level, owner, bh.getLocation(), b.radius * 0.9, b.power);
                Elements.douse(level, owner, bh.getLocation(), b.radius);
                Vec3 v = b.vel.subtract(n.scale(2 * b.vel.dot(n))).scale(0.75);
                if (n.y > 0.5 && v.y < 0.35) {
                    v = new Vec3(v.x, 0.35, v.z);
                }
                b.vel = v;
                b.pos = bh.getLocation().add(n.scale(b.radius * 0.7));
                Effects.waterImpact(level, b.pos, b.radius);
                level.playSound(null, b.pos.x, b.pos.y, b.pos.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.2F, 0.8F);
                if (++b.bounces > MAX_BOUNCES) {
                    it.remove();
                }
                continue;
            }
            b.pos = next;

            // arrasta quem estiver dentro da bola (sem sumir)
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(b.pos, b.pos).inflate(b.radius),
                    e -> e != owner && e.isAlive() && !e.isSpectator()
                            && !(e instanceof TamableAnimal && ((TamableAnimal) e).isTame()))) {
                Integer last = b.hitAt.get(e.getUUID());
                if (last != null && b.age - last < 10) {
                    continue;
                }
                b.hitAt.put(e.getUUID(), b.age);
                e.hurt(owner.damageSources().playerAttack(owner), b.damage);
                e.clearFire();
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                Vec3 push = b.vel.lengthSqr() > 1.0E-4 ? b.vel.normalize().scale(1.1) : Vec3.ZERO;
                e.setDeltaMovement(push.x, 0.55, push.z);
                e.hurtMarked = true;
            }

            // visual: bola grande de agua com espuma e respingos
            double s = b.radius * 0.7;
            level.sendParticles(ModParticles.WATER_WAVE.get(), b.pos.x, b.pos.y, b.pos.z, 4, s, s, s, 0.01);
            level.sendParticles(ModParticles.FOAM.get(), b.pos.x, b.pos.y + b.radius * 0.5, b.pos.z, 2, s, s * 0.5, s, 0.02);
            level.sendParticles(ModParticles.WATER_PUFF.get(), b.pos.x, b.pos.y, b.pos.z, 2, s, s, s, 0.02);
            level.sendParticles(ParticleTypes.SPLASH, b.pos.x, b.pos.y, b.pos.z, 5, s, s, s, 0.1);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BALLS.clear();
    }
}
