package com.colors.combat;

import com.colors.ClassManager;
import com.colors.capability.PlayerClassData;
import com.colors.item.RedSwordItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Logica do soco (roda so no servidor). */
public class CombatHandler {
    private static final double REACH = 3.5;
    private static final int PUNCH_COOLDOWN = 6;   // ticks entre um soco e outro (20 ticks = 1s)
    private static final int COMBO_WINDOW = 14;    // ticks para continuar o combo
    private static final int MAX_COMBO = 4;
    // Multiplicador de dano de cada soco do combo
    private static final double[] DAMAGE_MULT = {1.0, 1.0, 1.3, 2.0};
    private static final float FINISHER_KNOCKBACK = 1.1F;
    // Socos normais: o empurrao padrao do jogo e reduzido para esta fracao
    private static final double NORMAL_KNOCKBACK_FACTOR = 0.35;

    public static void punch(ServerPlayer player) {
        if (!ClassManager.isCombatMode(player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        PlayerClassData data = ClassManager.getData(player);
        if (data == null) {
            return;
        }

        long now = player.level().getGameTime();
        if (now < data.getNextPunchTime()) {
            return;
        }
        data.setNextPunchTime(now + PUNCH_COOLDOWN);

        if (now - data.getLastPunchTime() > COMBO_WINDOW) {
            data.setComboStep(0);
        }
        if (now - data.getLastPunchTime() > 200) {
            data.setZbBonus(0);
        }
        data.setLastPunchTime(now);
        int step = Math.min(data.getComboStep(), MAX_COMBO - 1);

        LivingEntity target = Targeting.melee(player, 3.4, 0.55);
        if (target == null) {
            if (RinAbilities.tryDetonateGround(player, data)) {
                return; // o Rin bateu no chao marcado
            }
            data.setComboStep(0); // errou: combo zera
            return;
        }

        boolean charged = Absorb.charged(player, data);
        double boost = charged ? Absorb.boost(data) : 1.0;
        boolean zb = ZeroBreaker.roll(player, data, target);
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * DAMAGE_MULT[step] * boost * (zb ? 3.0 * ZeroBreaker.powerMultiplier(player) : 1.0));
        target.invulnerableTime = 0; // permite acertar varios socos seguidos
        boolean hurt = target.hurt(player.damageSources().playerAttack(player), damage);

        boolean withSword = player.getMainHandItem().getItem() instanceof RedSwordItem
                && ClassManager.isImbued(player);
        if (hurt) {
            if (zb) {
                ZeroBreaker.trigger(player, target, data);
            } else {
                ZeroBreaker.onPunchLanded(data);
            }
            if (Effects.isSharp(player.getMainHandItem())) {
                Effects.slash(player.serverLevel(), player, target, step == MAX_COMBO - 1);
            }
            if (charged) {
                float yawR = player.getYRot() * ((float) Math.PI / 180F);
                target.knockback(Math.min(0.8 + boost * 0.5, 3.0), Math.sin(yawR), -Math.cos(yawR));
                Absorb.spend(player, data, target.position().add(0, target.getBbHeight() * 0.5, 0));
            }
            if (withSword) {
                target.setSecondsOnFire(3);
            }
            boolean finisher = (step == MAX_COMBO - 1);
            if (finisher) {
                float yawRad = player.getYRot() * ((float) Math.PI / 180F);
                target.knockback(FINISHER_KNOCKBACK, Math.sin(yawRad), -Math.cos(yawRad));
            } else {
                Vec3 motion = target.getDeltaMovement();
                target.setDeltaMovement(motion.x * NORMAL_KNOCKBACK_FACTOR, motion.y, motion.z * NORMAL_KNOCKBACK_FACTOR);
            }
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    finisher ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(),
                        finisher ? 15 : 5, 0.3, 0.3, 0.3, 0.1);
                if (withSword) {
                    serverLevel.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.5), target.getZ(),
                            finisher ? 20 : 8, 0.3, 0.3, 0.3, 0.05);
                    if (finisher) {
                        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(0.5),
                                target.getZ(), 1, 0, 0, 0, 0);
                    }
                }
            }
        }

        data.setComboStep(step + 1 >= MAX_COMBO ? 0 : step + 1);
    }

    private static LivingEntity findTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 reachVec = player.getLookAngle().scale(REACH);
        Vec3 end = eye.add(reachVec);
        AABB box = player.getBoundingBox().expandTowards(reachVec).inflate(1.0);

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                e -> !e.isSpectator() && e.isPickable() && e instanceof LivingEntity, REACH * REACH);
        if (hit == null) {
            return null;
        }

        // Nao acerta atraves de paredes
        BlockHitResult blockHit = player.level().clip(
                new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS
                && blockHit.getLocation().distanceToSqr(eye) < hit.getLocation().distanceToSqr(eye)) {
            return null;
        }
        return (LivingEntity) hit.getEntity();
    }
}
