package com.colors.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Mira e busca de alvos (servidor). */
public class Targeting {

    public record Hit(Vec3 pos, LivingEntity entity) {}

    /** Primeiro bloco ou criatura na mira. Retorna null se nao acertar nada. */
    public static Hit trace(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 reachVec = player.getLookAngle().scale(range);
        Vec3 end = eye.add(reachVec);

        BlockHitResult blockHit = player.level().clip(
                new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double blockDist = blockHit.getType() == HitResult.Type.MISS
                ? Double.MAX_VALUE : blockHit.getLocation().distanceToSqr(eye);

        AABB box = player.getBoundingBox().expandTowards(reachVec).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                e -> !e.isSpectator() && e.isPickable() && e instanceof LivingEntity, range * range);

        if (entityHit != null && entityHit.getLocation().distanceToSqr(eye) < blockDist) {
            return new Hit(entityHit.getLocation(), (LivingEntity) entityHit.getEntity());
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            return new Hit(blockHit.getLocation(), null);
        }
        return null;
    }

    /** Criatura viva mais proxima do ponto (ignorando o jogador e as ja atingidas). */
    public static LivingEntity nearest(ServerLevel level, ServerPlayer player, Vec3 from, double range,
                                       Set<LivingEntity> exclude) {
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(range),
                e -> e != player && e.isAlive() && !exclude.contains(e));
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : list) {
            double d = e.position().distanceToSqr(from);
            if (d < bestDist) {
                best = e;
                bestDist = d;
            }
        }
        return best;
    }

    /** Corpo a corpo com hitbox aumentada: acerta quem passar perto da mira (inflate = folga em blocos). */
    public static LivingEntity melee(ServerPlayer player, double reach, double inflate) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(reach));
        AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.5);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            AABB bb = e.getBoundingBox().inflate(inflate);
            Optional<Vec3> hit = bb.clip(eye, end);
            double d;
            if (hit.isPresent()) {
                d = hit.get().distanceToSqr(eye);
            } else if (bb.contains(eye)) {
                d = 0;
            } else {
                continue;
            }
            if (d < bestDist) {
                best = e;
                bestDist = d;
            }
        }
        if (best == null) {
            return null;
        }
        Vec3 center = best.position().add(0, best.getBbHeight() * 0.5, 0);
        BlockHitResult wall = player.level().clip(
                new ClipContext(eye, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS ? best : null;
    }

    /**
     * Mira assistida: se a mira passa perto de uma criatura (a folga cresce com a distancia),
     * o tiro vai nela. Precisa de linha de visao livre.
     */
    public static Hit assist(ServerPlayer player, double range, double baseRadius, double perBlock) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB box = new AABB(eye, eye.add(look.scale(range))).inflate(6.0);
        Hit best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator() && e.attackable()
                        && !(e instanceof net.minecraft.world.entity.TamableAnimal
                        && ((net.minecraft.world.entity.TamableAnimal) e).isTame()))) {
            Vec3 center = e.position().add(0, e.getBbHeight() * 0.5, 0);
            Vec3 rel = center.subtract(eye);
            double along = rel.dot(look);
            if (along < 1.0 || along > range) {
                continue;
            }
            double perp = rel.subtract(look.scale(along)).length();
            double allowed = baseRadius + perBlock * along + e.getBbWidth() * 0.5;
            if (perp > allowed) {
                continue;
            }
            BlockHitResult wall = player.level().clip(
                    new ClipContext(eye, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (wall.getType() != HitResult.Type.MISS) {
                continue;
            }
            double score = perp / allowed;
            if (score < bestScore) {
                bestScore = score;
                best = new Hit(center, e);
            }
        }
        return best;
    }
}
