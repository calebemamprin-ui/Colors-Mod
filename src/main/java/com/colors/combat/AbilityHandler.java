package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.data.Ability;
import com.colors.network.CooldownPacket;
import com.colors.network.ModNetwork;
import net.minecraft.core.BlockPos;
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
            message(player, ability.displayName + " desbloqueia no n\u00edvel " + ability.unlockLevel);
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

        int lvl = data.getLevel();
        double mult = LevelManager.powerMultiplier(lvl);
        boolean success = switch (ability) {
            case FIRE_BOLT -> fireBolt(player, mult, lvl);
            case FLAME_BURST -> flameBurst(player, mult, lvl);
            case HEAL -> heal(player, mult);
            case FLAME_DASH -> flameDash(player, mult, lvl);
            case IGNEOUS_BLAST -> igneousBlast(player, mult, lvl);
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

    /** Alcance, espessura, explosao de impacto e destruicao crescem com o nivel. */
    private static boolean fireBolt(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        double range = Math.min(25.0 + lvl * 0.3, 45.0);
        double thickness = Math.min(0.15 + lvl * 0.01, 0.55);
        double impactRadius = Math.min(1.0 + lvl * 0.07, 4.0);
        double power = LevelManager.destructionPower(lvl) * 0.6;

        Hit hit = trace(player, range);
        Vec3 end = hit != null ? hit.pos() : eye.add(look.scale(range));
        Vec3 start = eye.add(0, -0.25, 0).add(look.scale(0.8));
        Effects.beam(level, start, end, thickness);
        Effects.burst(level, start, ParticleTypes.FLAME, 8, 0.15, 0.05);

        if (hit != null) {
            DestructionHelper.destroySphere(level, player, hit.pos(), impactRadius, power);

            LivingEntity direct = hit.entity();
            if (direct != null) {
                direct.hurt(player.damageSources().playerAttack(player), (float) (6.0 * mult));
                direct.setSecondsOnFire(5);
            }
            List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(hit.pos(), hit.pos()).inflate(impactRadius),
                    e -> e != player && e != direct && e.isAlive());
            for (LivingEntity e : near) {
                e.hurt(player.damageSources().playerAttack(player), (float) (3.0 * mult));
                e.setSecondsOnFire(3);
            }
            Effects.impact(level, hit.pos(), impactRadius);
            sound(level, hit.pos(), SoundEvents.GENERIC_EXPLODE, 0.5F + (float) impactRadius * 0.15F, 1.5F);
        }
        sound(level, player.position(), SoundEvents.BLAZE_SHOOT, 0.9F, 1.1F);
        return true;
    }

    /** Cone de fogo: o alcance e a largura crescem com o nivel e ele queima blocos fracos. */
    private static boolean flameBurst(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3[] b = Effects.basis(look);

        double range = Math.min(6.0 + lvl * 0.12, 14.0);
        double tan = Math.min(0.8 + lvl * 0.004, 1.2);
        double power = LevelManager.destructionPower(lvl) * 0.5;

        // Destroi blocos fatia por fatia e para quando encontra um bloco que nao quebra
        double reach = range;
        for (int d = 1; d <= (int) range; d++) {
            double radius = Math.min(d * tan * 0.6, 5.0);
            int r = (int) Math.ceil(radius);
            Vec3 center = eye.add(look.scale(d));
            for (int a = -r; a <= r; a++) {
                for (int c = -r; c <= r; c++) {
                    if (a * a + c * c > radius * radius) {
                        continue;
                    }
                    Vec3 p = center.add(b[0].scale(a)).add(b[1].scale(c));
                    DestructionHelper.tryDestroy(level, BlockPos.containing(p), player, power);
                }
            }
            BlockPos centerPos = BlockPos.containing(center);
            if (!level.getBlockState(centerPos).getCollisionShape(level, centerPos).isEmpty()) {
                reach = d;
                break;
            }
        }

        // Dano em quem estiver dentro do cone
        double minDot = 1.0 / Math.sqrt(1.0 + tan * tan);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(reach), e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            Vec3 to = target.position().add(0, target.getBbHeight() / 2.0, 0).subtract(eye);
            double dist = to.length();
            if (dist > reach || dist < 0.01 || to.normalize().dot(look) < minDot) {
                continue;
            }
            target.hurt(player.damageSources().playerAttack(player), (float) (5.0 * mult));
            target.setSecondsOnFire(5 + lvl / 10);
        }

        // Visual: faixas de chamas que se alargam em cone, soltas para frente
        Vec3 start = eye.add(0, -0.3, 0).add(look.scale(0.6));
        for (int d = 1; d <= (int) reach; d++) {
            double radius = Math.min(d * tan * 0.6, 5.0);
            Vec3 center = start.add(look.scale(d));
            int points = 5 + d;
            for (int i = 0; i < points; i++) {
                double angle = level.random.nextDouble() * 2 * Math.PI;
                double rr = radius * Math.sqrt(level.random.nextDouble());
                Vec3 p = center.add(b[0].scale(Math.cos(angle) * rr)).add(b[1].scale(Math.sin(angle) * rr));
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 0, look.x, look.y, look.z, 0.25);
                if (i % 3 == 0) {
                    level.sendParticles(Effects.FIRE_DUST, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
            }
        }
        Vec3 tip = start.add(look.scale(reach));
        Effects.burst(level, start, ParticleTypes.FLAME, 15, 0.2, 0.1);
        Effects.burst(level, tip, ParticleTypes.SMOKE, 12, 0.6, 0.05);
        sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.7F);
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

        Vec3 base = player.position();
        Effects.spiral(level, base, 0.9, 2.2, 2.0, 28, Effects.HEAL_DUST, 0.0);
        Effects.spiral(level, base, 0.9, 2.2, 2.0, 28, Effects.HEAL_DUST, Math.PI);
        Effects.ring(level, base.add(0, 0.1, 0), 2.5, 24, Effects.HEAL_DUST);
        Effects.burst(level, base.add(0, 1.0, 0), ParticleTypes.HEART, 8, 0.6, 0.0);

        for (Player ally : allies) {
            ally.heal(amount * 0.5F);
            Vec3 ap = ally.position();
            Effects.spiral(level, ap, 0.7, 2.0, 1.5, 18, Effects.HEAL_DUST, 0.0);
            Effects.burst(level, ap.add(0, 1.0, 0), ParticleTypes.HEART, 5, 0.4, 0.0);
        }
        sound(level, base, SoundEvents.PLAYER_LEVELUP, 0.6F, 1.5F);
        return true;
    }

    private static boolean flameDash(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        Vec3 dir = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        double power = LevelManager.destructionPower(lvl) * 0.6;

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

        Vec3 from = player.position().add(0, 0.6, 0);
        Effects.beam(level, from, from.add(dir.scale(5.0)), 0.35);
        Effects.burst(level, from, ParticleTypes.FLAME, 20, 0.4, 0.08);
        Effects.burst(level, from, ParticleTypes.SMOKE, 10, 0.4, 0.04);

        player.setDeltaMovement(dir.x * 1.8, 0.15, dir.z * 1.8);
        player.hurtMarked = true;
        player.fallDistance = 0;
        sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
        return true;
    }

    private static boolean igneousBlast(ServerPlayer player, double mult, int lvl) {
        Hit hit = trace(player, Math.min(30.0 + lvl * 0.3, 50.0));
        if (hit == null) {
            message(player, "Sem alvo ao alcance!");
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 center = hit.pos();
        double radius = Math.min(2.0 + lvl / 10.0, 6.0);
        double power = LevelManager.destructionPower(lvl);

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

        // Visual: nucleo, ondas de choque, coluna de fogo, chuva de lava e fumaca
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        Effects.burst(level, center, Effects.FIRE_DUST, (int) (30 + radius * 8), radius * 0.5, 0.15);
        Effects.burst(level, center, ParticleTypes.FLAME, (int) (40 + radius * 10), radius * 0.5, 0.2);
        Effects.shockwave(level, center.add(0, 0.3, 0), radius, 36, ParticleTypes.FLAME);
        Effects.shockwave(level, center.add(0, 0.6, 0), radius * 1.4, 44, Effects.FIRE_DUST);
        Effects.ring(level, center.add(0, 0.2, 0), radius, 40, Effects.FIRE_DUST);
        Effects.pillar(level, center, 5.0 + radius);
        Effects.burst(level, center.add(0, 1.0, 0), ParticleTypes.LAVA, (int) (20 + radius * 6), radius * 0.6, 0.0);
        Effects.burst(level, center.add(0, 1.0, 0), ParticleTypes.LARGE_SMOKE, 25, radius * 0.6, 0.05);
        sound(level, center, SoundEvents.GENERIC_EXPLODE, 1.6F, 0.9F);
        sound(level, center, SoundEvents.BLAZE_SHOOT, 1.2F, 0.6F);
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

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void message(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
