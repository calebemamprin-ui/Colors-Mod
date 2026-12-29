package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.particle.ModParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
 *
 * Alvo: primeiro quem o dono atacou por ultimo (ate 10 segundos atras, mob OU jogador);
 * se nao houver, os inimigos mais proximos (monstros, depois jogadores, depois outros).
 * Quando tem alvo, a esfera so explode nele (nao em quem estiver no caminho).
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class WaterOrbs {
    private static final int MAX_AGE = 90;        // 4,5 segundos
    private static final int RECENT_TICKS = 200;  // "ultimo alvo" vale por 10 segundos
    private static final double MAX_SPEED = 1.0;
    private static final double TURN = 0.18;      // quanto ela vira em direcao ao alvo por tick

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
        final boolean fire;
        int age = 0;

        Orb(ServerLevel level, UUID owner, Vec3 pos, Vec3 vel, LivingEntity target,
            float damage, double splash, double power, boolean fire) {
            this.fire = fire;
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

    /** Alvo "automatico": criatura viva, que nao seja o dono nem um pet domesticado. Jogadores valem. */
    private static boolean isValidTarget(LivingEntity e, ServerPlayer owner) {
        if (e == owner || !e.isAlive() || e.isSpectator() || !e.attackable()) {
            return false;
        }
        return !(e instanceof TamableAnimal && ((TamableAnimal) e).isTame());
    }

    /** Ultima criatura que o dono atacou (recentemente e ao alcance), ou null. */
    private static LivingEntity priorityTarget(ServerLevel level, ServerPlayer owner, double maxDist) {
        PlayerClassData data = ClassManager.getData(owner);
        if (data == null || data.getLastTarget() == null
                || level.getGameTime() - data.getLastTargetTick() > RECENT_TICKS) {
            return null;
        }
        Entity e = level.getEntity(data.getLastTarget());
        if (!(e instanceof LivingEntity)) {
            return null;
        }
        LivingEntity target = (LivingEntity) e;
        if (target == owner || !target.isAlive() || target.isSpectator()
                || target.distanceToSqr(owner) > maxDist * maxDist) {
            return null;
        }
        return target;
    }

    private static int category(LivingEntity e) {
        return e instanceof Enemy ? 0 : (e instanceof Player ? 1 : 2);
    }

    public static void launch(ServerPlayer player, double mult, int lvl) {
        launch(player, mult, lvl, false);
    }

    /** fire = bolas de fogo (menos teleguiadas, queimam e explodem); senao esferas d'agua. */
    public static void launch(ServerPlayer player, double mult, int lvl, boolean fire) {
        ServerLevel level = player.serverLevel();
        int count = Math.min(3 + lvl / 20, 6);
        double seek = Math.min(24.0 + lvl * 0.3, 40.0);
        double splash = Math.min(1.0 + lvl * 0.03, 2.5) + (fire ? 0.3 : 0.0);
        double power = LevelManager.destructionPower(lvl) * (fire ? 0.4 : 0.25);

        // Todas as esferas vao no ultimo alvo atacado; sem ele, se dividem entre os inimigos mais proximos
        LivingEntity priority = priorityTarget(level, player, seek * 1.5);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(seek), e -> isValidTarget(e, player));
        candidates.sort(Comparator.comparingInt(WaterOrbs::category)
                .thenComparingDouble(e -> e.distanceToSqr(player)));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3[] b = Effects.basis(look);
        for (int i = 0; i < count; i++) {
            double spread = i - (count - 1) / 2.0;
            Vec3 pos = eye.add(look.scale(0.8)).add(b[0].scale(spread * 0.45)).add(0, -0.1, 0);
            Vec3 vel = look.scale(0.4).add(b[0].scale(spread * 0.22)).add(b[1].scale(0.12));
            LivingEntity target = priority != null ? priority
                    : (candidates.isEmpty() ? null : candidates.get(i % candidates.size()));
            ORBS.add(new Orb(level, player.getUUID(), pos, vel, target, (float) (6.0 * mult), splash, power, fire));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                fire ? SoundEvents.FIRECHARGE_USE : SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8F, 1.5F);
        Effects.burst(level, eye.add(look.scale(0.8)), (fire ? ModParticles.FIRE_PUFF.get() : ModParticles.WATER_BLOB.get()), 15, 0.4, 0.05);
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

            // Se o alvo morreu: vai no ultimo alvo atacado pelo dono, senao no mais proximo
            if (o.target == null || !o.target.isAlive() || o.target.level() != level) {
                LivingEntity best = priorityTarget(level, owner, 48.0);
                if (best == null) {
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
                }
                o.target = best;
            }

            // Persegue o alvo (vira aos poucos) ou segue em frente
            if (o.target != null && o.age > 2) {
                Vec3 targetPos = o.target.position().add(0, o.target.getBbHeight() * 0.5, 0);
                Vec3 desired = targetPos.subtract(o.pos);
                if (desired.lengthSqr() > 1.0E-4) {
                    double turn = o.fire ? 0.07 : TURN;
                    o.vel = o.vel.scale(1.0 - turn).add(desired.normalize().scale(MAX_SPEED * turn));
                }
            }
            double speed = o.vel.length();
            if (speed > MAX_SPEED) {
                o.vel = o.vel.scale(MAX_SPEED / speed);
            } else if (speed < 0.5) {
                o.vel = o.vel.scale(1.05);
            }

            // Movimento e colisoes (com alvo definido, so explode nele; sem alvo, em qualquer inimigo)
            Vec3 next = o.pos.add(o.vel);
            BlockHitResult blockHit = level.clip(new ClipContext(o.pos, next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, owner));
            LivingEntity hitEntity = null;
            List<LivingEntity> sweep = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(o.pos, next).inflate(0.5),
                    e -> e != owner && e.isAlive()
                            && (o.target != null ? e == o.target : isValidTarget(e, owner)));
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
            if (o.fire) {
                level.sendParticles(ModParticles.FIRE_BIG.get(), o.pos.x, o.pos.y, o.pos.z, 1, 0, 0, 0, 0.0);
                level.sendParticles(ModParticles.FIRE_PUFF.get(), o.pos.x, o.pos.y, o.pos.z, 2, 0.12, 0.12, 0.12, 0.02);
                level.sendParticles(ParticleTypes.FLAME, o.pos.x, o.pos.y, o.pos.z, 1, 0.1, 0.1, 0.1, 0.01);
                if (o.age % 3 == 0) {
                    level.sendParticles(ParticleTypes.SMOKE, o.pos.x, o.pos.y, o.pos.z, 1, 0.1, 0.1, 0.1, 0.0);
                }
            } else {
                level.sendParticles(ModParticles.WATER_ORB.get(), o.pos.x, o.pos.y, o.pos.z, 1, 0, 0, 0, 0.0);
                level.sendParticles(ModParticles.WATER_BLOB.get(), o.pos.x, o.pos.y, o.pos.z, 2, 0.1, 0.1, 0.1, 0.02);
                level.sendParticles(ModParticles.WATER_PUFF.get(), o.pos.x, o.pos.y, o.pos.z, 1, 0.12, 0.12, 0.12, 0.01);
                if (o.age % 3 == 0) {
                    level.sendParticles(ParticleTypes.BUBBLE, o.pos.x, o.pos.y, o.pos.z, 1, 0.1, 0.1, 0.1, 0.0);
                }
            }
        }
    }

    private static void detonateFire(ServerLevel level, ServerPlayer owner, Orb orb, Vec3 at, LivingEntity direct) {
        if (direct != null) {
            direct.hurt(owner.damageSources().playerAttack(owner), orb.damage);
            direct.setSecondsOnFire(5);
        }
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(orb.splash), e -> e != direct && isValidTarget(e, owner));
        for (LivingEntity e : near) {
            e.hurt(owner.damageSources().playerAttack(owner), orb.damage * 0.5F);
            e.setSecondsOnFire(3);
        }
        DestructionHelper.destroySphere(level, owner, at, orb.splash, orb.power);
        Effects.impact(level, at, orb.splash);
        Elements.cook(level, new AABB(at, at).inflate(orb.splash + 0.5));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    private static void detonate(ServerLevel level, ServerPlayer owner, Orb orb, Vec3 at, LivingEntity direct) {
        if (orb.fire) {
            detonateFire(level, owner, orb, at, direct);
            return;
        }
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
        Elements.douse(level, owner, at, orb.splash + 1.0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ORBS.clear();
    }
}
