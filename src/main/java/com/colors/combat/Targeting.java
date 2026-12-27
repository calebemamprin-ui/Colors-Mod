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
}
