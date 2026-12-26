package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.data.Ability;
import com.colors.data.PlayerClass;
import com.colors.network.CooldownPacket;
import com.colors.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Executa as habilidades (roda so no servidor). */
public class AbilityHandler {

    private record Hit(Vec3 pos, LivingEntity entity) {}

    public static void cast(ServerPlayer player, int slot) {
        if (!ClassManager.isCombatMode(player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        PlayerClassData data = ClassManager.getData(player);
        if (data == null) {
            return;
        }
        List<Ability> abilities = Ability.forClass(data.getPlayerClass());
        if (slot < 0 || slot >= abilities.size()) {
            return;
        }
        Ability ability = abilities.get(slot);
        long now = player.level().getGameTime();

        if (data.getLevel() < ability.unlockLevel) {
            message(player, ability.displayName + " desbloqueia no nivel " + ability.unlockLevel);
            return;
        }
        long remaining = data.getCooldownEnd(ability.ordinal()) - now;
        if (remaining > 0) {
            message(player, ability.displayName + " em recarga (" + (int) Math.ceil(remaining / 20.0) + "s)");
            return;
        }
        if (data.getEnergy() < ability.cost) {
            message(player, data.getPlayerClass().energyName() + " insuficiente!");
            return;
        }

        double mult = LevelManager.powerMultiplier(data.getLevel());
        boolean success = switch (ability) {
            case FIRE_BOLT -> fireBolt(player, mult);
            case FLAME_BURST -> flameBurst(player, mult);
            case HEAL -> heal(player, mult);
            case FLAME_DASH -> flameDash(player, mult, data.getLevel());
            case CRIMSON_BLAST -> crimsonBlast(player, mult, data.getLevel());
            default -> false;
        };
        if (!success) {
            return;
        }

        data.setEnergy(data.getEnergy() - ability.cost);
        data.setCooldownEnd(ability.ordinal(), now + ability.cooldown);
        ModNetwork.sendToPlayer(player, new CooldownPacket(ability.ordinal(), ability.cooldown));
        ClassManager.sync(player);
    }

    // ---------------------------------------------------------------- RED

    private static boolean fireBolt(ServerPlayer player, double mult) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Hit hit = trace(player, 25.0);
        Vec3 end = hit != null ? hit.pos() : eye.add(look.scale(25.0));

        Vec3 start = eye.add(0, -0.2, 0).add(look.scale(0.8));
        trail(level, start, end, ParticleTypes.FLAME);

        if (hit != null) {
            if (hit.entity() != null) {
                hit.entity().hurt(player.damageSources().playerAttack(player), (float) (6.0 * mult));
                hit.entity().setSecondsOnFire(4);
            }
            level.sendParticles(ParticleTypes.LAVA, end.x, end.y, end.z, 6, 0.2, 0.2, 0.2, 0.0);
            level.sendParticles(ParticleTypes.SMOKE, end.x, end.y, end.z, 6, 0.2, 0.2, 0.2, 0.02);
        }
        sound(level, player.position(), SoundEvents.BLAZE_SHOOT, 0.8F, 1.2F);
        return true;
    }

    private static boolean flameBurst(ServerPlayer player, double mult) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = 6.0;

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            Vec3 to = target.position().add(0, target.getBbHeight() / 2.0, 0).subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 0.01 || to.normalize().dot(look) < 0.6) {
                continue;
            }
            target.hurt(player.damageSources().playerAttack(player), (float) (5.0 * mult));
            target.setSecondsOnFire(5);
        }

        Vec3 start = eye.add(0, -0.3, 0).add(look.scale(0.7));
        for (int i = 0; i < 30; i++) {
            Vec3 dir = look.add(level.random.nextGaussian() * 0.15,
                    level.random.nextGaussian() * 0.15,
                    level.random.nextGaussian() * 0.15);
            level.sendParticles(ParticleTypes.FLAME, start.x, start.y, start.z, 0,
                    dir.x, dir.y, dir.z, 0.4 + level.random.nextDouble() * 0.3);
        }
        sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 1.0F);
        return true;
    }

    private static boolean heal(ServerPlayer player, double mult) {
        ServerLevel level = player.serverLevel();
        float amount = (float) (8.0 * mult);

        List<Player> allies = level.getEntitiesOfClass(Player.class,
                player.getBoundingBox().inflate(6.0), p -> p != player && p.isAlive());
        boolean allyHurt = false;
        for (Player ally : allies) {
            if (ally.getHealth() < ally.getMaxHealth()) {
                allyHurt = true;
                break;
            }
        }
        if (player.getHealth() >= player.getMaxHealth() && !allyHurt) {
            message(player, "Vida cheia!");
            return false;
        }

        player.heal(amount);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        for (Player ally : allies) {
            ally.heal(amount * 0.5F);
            level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + 1.0, ally.getZ(), 5, 0.4, 0.5, 0.4, 0.1);
        }
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.6, 0.5, 0.1);
        sound(level, player.position(), SoundEvents.PLAYER_LEVELUP, 0.6F, 1.5F);
        return true;
    }

    private static boolean flameDash(ServerPlayer player, double mult, int playerLevel) {
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        Vec3 dir = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        double power = LevelManager.destructionPower(playerLevel) * 0.6;

        // Quebra blocos fracos no caminho (pes e cabeca)
        for (int i = 1; i <= 4; i++) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos pos = BlockPos.containing(player.getX() + dir.x * i, player.getY() + dy, player.getZ() + dir.z * i);
                DestructionHelper.tryDestroy(level, pos, player, power);
            }
        }

        // Dano em quem estiver no caminho
        AABB path = player.getBoundingBox().expandTowards(dir.scale(5.0)).inflate(0.5);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, path, e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            target.hurt(player.damageSources().playerAttack(player), (float) (6.0 * mult));
            target.setSecondsOnFire(4);
        }

        for (int i = 0; i <= 4; i++) {
            level.sendParticles(ParticleTypes.FLAME, player.getX() + dir.x * i, player.getY() + 0.5,
                    player.getZ() + dir.z * i, 10, 0.3, 0.3, 0.3, 0.02);
        }

        player.setDeltaMovement(dir.x * 1.8, 0.15, dir.z * 1.8);
        player.hurtMarked = true;
        player.fallDistance = 0;
        sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
        return true;
    }

    private static boolean crimsonBlast(ServerPlayer player, double mult, int playerLevel) {
        Hit hit = trace(player, 30.0);
        if (hit == null) {
            message(player, "Sem alvo ao alcance!");
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 center = hit.pos();
        double radius = Math.min(2.0 + playerLevel / 10.0, 6.0);
        double power = LevelManager.destructionPower(playerLevel);

        DestructionHelper.destroySphere(level, player, center, radius, power);

        double damageRadius = radius * 1.5;
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(damageRadius), e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            double dist = target.position().distanceTo(center);
            if (dist > damageRadius) {
                continue;
            }
            double falloff = 1.0 - 0.5 * (dist / damageRadius);
            target.hurt(player.damageSources().playerAttack(player), (float) (16.0 * mult * falloff));
            target.setSecondsOnFire(6);
            Vec3 push = target.position().subtract(center);
            if (push.horizontalDistanceSqr() > 1.0E-4) {
                target.knockback(0.8, -push.x, -push.z);
            }
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 60, radius / 2, radius / 2, radius / 2, 0.1);
        sound(level, center, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.9F);
        return true;
    }

    // ------------------------------------------------------------ AUXILIARES

    /** Procura o primeiro bloco ou criatura na mira. Retorna null se nao acertar nada. */
    private static Hit trace(ServerPlayer player, double range) {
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

    private static void trail(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particle) {
        Vec3 diff = to.subtract(from);
        double length = diff.length();
        if (length < 0.1) {
            return;
        }
        Vec3 step = diff.normalize().scale(0.6);
        int n = (int) (length / 0.6);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(step.scale(i));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0);
        }
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void message(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
