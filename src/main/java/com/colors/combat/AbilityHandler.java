package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.combat.Targeting.Hit;
import com.colors.data.Ability;
import com.colors.network.CooldownPacket;
import com.colors.network.ModNetwork;
import com.colors.particle.ModParticles;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Executa as habilidades (roda so no servidor). */
public class AbilityHandler {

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
        if (ability == Ability.THUNDER_IMPACT && data.getLeapPhase() == 2) {
            LeapEvents.launch(player, data, now); // segundo toque: lanca
            return;
        }

        if (data.getLevel() < ability.unlockLevel) {
            message(player, ability.displayName + " desbloqueia no n\u00edvel " + ability.unlockLevel);
            return;
        }
        long remaining = data.getCooldownEnd(ability.ordinal()) - now;
        if (remaining > 0) {
            message(player, ability.displayName + " em recarga (" + (int) Math.ceil(remaining / 20.0) + "s)");
            return;
        }
        double jetFactor = data.getPlayerClass() == com.colors.data.PlayerClass.JET_HUMAN ? 0.1 : 1.0; // tecnologia, nao Pulse
        int cost = Math.max(1, (int) Math.ceil(ability.cost * ZeroBreaker.costMultiplier(player) * jetFactor));
        if (data.getEnergy() < cost) {
            message(player, data.getPlayerClass().energyName() + " insuficiente!");
            return;
        }

        int lvl = data.getLevel();
        double mult = LevelManager.powerMultiplier(lvl);
        boolean success = switch (ability) {
            case FIRE_BOLT -> fireBolt(player, mult, lvl);
            case FLAME_BURST -> ProgressiveAttacks.flameBurst(player, mult, lvl);
            case FLAME_IMBUE -> flameImbue(player, data, now, lvl);
            case HEAL -> heal(player, mult);
            case FLAME_DASH -> flameDash(player, mult, lvl);
            case IGNEOUS_BLAST -> igneousBlast(player, mult, lvl);
            case WATER_ORBS -> waterOrbs(player, mult, lvl);
            case LIGHTNING_DASH -> lightningDash(player, mult, lvl);
            case WATER_BUBBLE -> waterBubble(player, data, now, lvl);
            case OVERCHARGE -> overcharge(player, data, now, lvl);
            case TIDAL_WAVE -> tidalWave(player, mult, lvl);
            case THUNDER_IMPACT -> thunderImpact(player, data, now, lvl);
            case WIND_SLASH -> ProgressiveAttacks.windSlash(player, mult, lvl);
            case WIND_VORTEX -> GreenAbilities.vortex(player, mult, lvl);
            case ABSORB -> GreenAbilities.absorb(player, data, now, lvl);
            case WIND_DASH -> GreenAbilities.windDash(player, mult, lvl);
            case HURRICANE -> GreenAbilities.hurricane(player, mult, lvl);
            case JET_LASER -> JetAbilities.laser(player, data, now, mult, lvl);
            case JET_ORBS -> JetAbilities.orbs(player, mult, lvl);
            case JET_KICK -> JetAbilities.kick(player, mult, lvl);
            case JET_BARRIER -> JetAbilities.barrier(player, lvl);
            case JET_MISSILES -> JetAbilities.missiles(player, mult, lvl);
            case JET_CANNON -> JetAbilities.cannon(player, mult, lvl);
            case BYN_BALL -> BynAbilities.ball(player, mult, lvl);
            case BYN_BEAM -> BynAbilities.beam(player, mult, lvl);
            case BYN_GLITCH -> BynAbilities.glitch(player, mult, lvl);
            case BYN_RAIN -> BynAbilities.rain(player, mult, lvl);
            case BYN_VORTEX -> BynAbilities.vortex(player, mult, lvl);
            case BYN_COLLAPSE -> BynAbilities.collapse(player, mult, lvl);
            default -> false;
        };
        if (!success) {
            return;
        }

        data.setEnergy(data.getEnergy() - cost);
        data.setCooldownEnd(ability.ordinal(), now + ability.cooldown);
        ModNetwork.sendToPlayer(player, new CooldownPacket(ability.ordinal(), ability.cooldown));
        ClassManager.sync(player);
    }

    // =================================================================== RED

    /** Alcance, espessura, explosao de impacto e destruicao crescem com o nivel. */
    private static boolean fireBolt(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        if (player.isShiftKeyDown()) {
            // Variante (SHIFT): 3 bolas de fogo levemente teleguiadas
            WaterOrbs.launch(player, mult, lvl, true);
            return true;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        double range = Math.min(25.0 + lvl * 0.3, 45.0);
        double thickness = Math.min(0.15 + lvl * 0.01, 0.55);
        double impactRadius = Math.min(1.0 + lvl * 0.07, 4.0);
        double power = LevelManager.destructionPower(lvl) * 0.6;

        Hit hit = Targeting.trace(player, range);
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
            Elements.cook(level, new AABB(hit.pos(), hit.pos()).inflate(impactRadius + 0.5));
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
        int[] debris = {DestructionHelper.DEBRIS_BUDGET};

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
                    DestructionHelper.tryDestroy(level, BlockPos.containing(p), player, power, debris);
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

        Elements.cookCone(level, eye, look, reach, minDot);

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
                if (i % 2 == 0) {
                    level.sendParticles(ModParticles.FIRE_PUFF.get(), p.x, p.y, p.z, 0, look.x, look.y, look.z, 0.22);
                }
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

    /** Imbui a espada e o escudo com fogo (sem isso as armas do Red nao tem fogo). */
    private static boolean flameImbue(ServerPlayer player, PlayerClassData data, long now, int lvl) {
        ServerLevel level = player.serverLevel();
        int duration = Math.min(300 + lvl * 6, 900);
        data.setImbueEnd(now + duration);

        Vec3 base = player.position();
        Effects.spiral(level, base, 0.8, 2.0, 2.5, 30, Effects.FIRE_DUST, 0.0);
        Effects.spiral(level, base, 0.8, 2.0, 2.5, 30, Effects.FIRE_DUST, Math.PI);
        Effects.ring(level, base.add(0, 0.1, 0), 1.6, 24, ParticleTypes.FLAME);
        Effects.burst(level, base.add(0, 1.0, 0), ParticleTypes.FLAME, 20, 0.5, 0.05);
        sound(level, base, SoundEvents.FIRECHARGE_USE, 1.0F, 1.2F);
        sound(level, base, SoundEvents.BLAZE_SHOOT, 0.6F, 0.8F);
        message(player, "Armas imbu\u00eddas com fogo por " + (duration / 20) + "s");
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
        Vec3 dir = player.getLookAngle();
        double power = LevelManager.destructionPower(lvl) * 0.6;
        int[] debris = {DestructionHelper.DEBRIS_BUDGET};

        // Quebra blocos fracos no caminho (pes e cabeca)
        for (int i = 1; i <= 4; i++) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos pos = BlockPos.containing(player.getX() + dir.x * i, player.getY() + 0.9 + dir.y * i + dy - 1, player.getZ() + dir.z * i);
                DestructionHelper.tryDestroy(level, pos, player, power, debris);
            }
        }

        // Dano em quem estiver no caminho
        AABB path = player.getBoundingBox().expandTowards(dir.scale(5.0)).inflate(0.5);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, path, e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            target.hurt(player.damageSources().playerAttack(player), (float) (6.0 * mult));
            target.setSecondsOnFire(4);
        }

        Elements.cook(level, path);
        Vec3 from = player.position().add(0, 0.6, 0);
        Effects.beam(level, from, from.add(dir.scale(5.0)), 0.35);
        Effects.burst(level, from, ParticleTypes.FLAME, 20, 0.4, 0.08);
        Effects.burst(level, from, ParticleTypes.SMOKE, 10, 0.4, 0.04);

        player.setDeltaMovement(dir.x * 1.8, dir.y * 1.8 + 0.1, dir.z * 1.8);
        player.hurtMarked = true;
        player.fallDistance = 0;
        sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
        return true;
    }

    private static boolean igneousBlast(ServerPlayer player, double mult, int lvl) {
        Hit hit = Targeting.trace(player, Math.min(30.0 + lvl * 0.3, 50.0));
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

        Elements.cook(level, new AABB(center, center).inflate(damageRadius));

        // Visual: nucleo, ondas de choque, coluna de fogo, chuva de lava e fumaca
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        Effects.burst(level, center, Effects.FIRE_DUST, (int) (30 + radius * 8), radius * 0.5, 0.15);
        Effects.burst(level, center, ParticleTypes.FLAME, (int) (40 + radius * 10), radius * 0.5, 0.2);
        Effects.burst(level, center, ModParticles.FIRE_BIG.get(), (int) (15 + radius * 4), radius * 0.6, 0.15);
        Effects.burst(level, center, ModParticles.FIRE_PUFF.get(), (int) (30 + radius * 6), radius * 0.6, 0.2);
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

    // =================================================================== BLUE

    /** Esferas d'Agua teleguiadas (a logica de movimento esta em WaterOrbs). */
    private static boolean waterOrbs(ServerPlayer player, double mult, int lvl) {
        WaterOrbs.launch(player, mult, lvl);
        return true;
    }

    /** Pulao gigante: o resto (lancamento e explosao) acontece no LeapEvents. */
    private static boolean thunderImpact(ServerPlayer player, PlayerClassData data, long now, int lvl) {
        if (data.getLeapPhase() != 0) {
            message(player, "Impacto j\u00e1 em andamento!");
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 dir = flatDirection(player);
        double vy = Math.min(1.3 + lvl * 0.01, 1.7);
        player.setDeltaMovement(dir.x * 0.3, vy, dir.z * 0.3);
        player.hurtMarked = true;
        player.fallDistance = 0;
        data.setLeapPhase(1);
        data.setLeapStart(now);
        data.setLeapMaxY(player.getY());

        Vec3 feet = player.position();
        Effects.ring(level, feet.add(0, 0.1, 0), 1.8, 28, Effects.LIGHTNING_DUST);
        Effects.shockwave(level, feet.add(0, 0.2, 0), 2.5, 20, ModParticles.SPARK.get());
        Effects.burst(level, feet.add(0, 0.3, 0), ParticleTypes.ELECTRIC_SPARK, 30, 0.6, 0.3);
        sound(level, feet, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.6F);
        return true;
    }

    /** Explosao de raios no ponto de impacto (chamada pelo LeapEvents quando o Blue colide). */
    public static void thunderExplosion(ServerPlayer player, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position().add(0, 0.4, 0);
        double mult = LevelManager.powerMultiplier(lvl);
        double radius = Math.min(3.5 + lvl * 0.08, 8.0);
        double blockRadius = Math.min(2.5 + lvl * 0.06, 6.0);
        double power = LevelManager.destructionPower(lvl) * 0.8;

        DestructionHelper.destroySphere(level, player, pos, blockRadius, power);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(radius), e -> e != player && e.isAlive());
        for (LivingEntity e : targets) {
            double dist = e.position().distanceTo(pos);
            if (dist > radius) {
                continue;
            }
            double falloff = 1.0 - 0.5 * (dist / radius);
            e.hurt(player.damageSources().playerAttack(player), (float) (18.0 * mult * falloff));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            Vec3 push = e.position().subtract(pos);
            if (push.horizontalDistanceSqr() > 1.0E-4) {
                e.knockback(1.0, -push.x, -push.z);
            }
        }

        // Visual: raio central, raios que se espalham em estrela, raios caindo em volta e onda de faiscas
        strike(level, pos);
        Vec3 core = pos.add(0, 0.5, 0);
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8 + level.random.nextDouble() * 0.3;
            Effects.lightning(level, core, pos.add(Math.cos(a) * radius, 0.3, Math.sin(a) * radius), 0.8);
        }
        for (int i = 0; i < 3; i++) {
            double a = level.random.nextDouble() * 2 * Math.PI;
            double r = radius * (0.5 + level.random.nextDouble() * 0.5);
            strike(level, pos.add(Math.cos(a) * r, 0, Math.sin(a) * r));
        }
        Effects.ring(level, pos.add(0, 0.2, 0), radius, 40, Effects.LIGHTNING_DUST);
        Effects.shockwave(level, pos.add(0, 0.3, 0), radius, 40, ModParticles.SPARK.get());
        Effects.burst(level, core, ParticleTypes.ELECTRIC_SPARK, 70, radius * 0.4, 0.4);
        Effects.burst(level, core, ParticleTypes.FLASH, 1, 0.0, 0.0);
        player.fallDistance = 0;
        sound(level, pos, SoundEvents.GENERIC_EXPLODE, 1.2F, 1.2F);
    }

    /** Teleporte em alta velocidade com rastro de raios; o alcance cresce com o nivel. */
    private static boolean lightningDash(ServerPlayer player, double mult, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        double range = Math.min(8.0 + lvl * 0.12, 16.0);

        double best = 0;
        for (double d = 0.5; d <= range; d += 0.5) {
            AABB box = player.getBoundingBox().move(dir.x * d, dir.y * d, dir.z * d);
            if (!level.noCollision(player, box)) {
                break;
            }
            best = d;
        }
        if (best < 1.0) {
            message(player, "Caminho bloqueado!");
            return false;
        }

        // Dano em quem estiver no caminho
        AABB path = player.getBoundingBox().expandTowards(dir.scale(best)).inflate(0.8);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, path, e -> e != player && e.isAlive());
        for (LivingEntity target : targets) {
            target.hurt(player.damageSources().playerAttack(player), (float) (5.0 * mult));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }

        Vec3 from = player.position().add(0, 0.9, 0);
        Vec3 to = from.add(dir.scale(best));
        Effects.lightning(level, from, to, 0.5);
        Effects.lightning(level, from.add(0, 0.5, 0), to.add(0, 0.5, 0), 0.6);
        Effects.lightning(level, from.add(0, -0.4, 0), to.add(0, -0.4, 0), 0.4);
        Effects.burst(level, from, ParticleTypes.ELECTRIC_SPARK, 20, 0.4, 0.3);
        Effects.burst(level, to, ParticleTypes.ELECTRIC_SPARK, 25, 0.5, 0.4);
        Effects.ring(level, to.add(0, -0.7, 0), 1.2, 16, Effects.LIGHTNING_DUST);

        player.connection.teleport(player.getX() + dir.x * best, player.getY() + dir.y * best, player.getZ() + dir.z * best,
                player.getYRot(), player.getXRot());
        player.setDeltaMovement(dir.x * 0.7, 0, dir.z * 0.7);
        player.hurtMarked = true;
        player.fallDistance = 0;
        sound(level, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 2.0F);
        sound(level, from, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 1.6F);
        return true;
    }

    /** Bolha: absorve dano, apaga o fogo e afasta os inimigos proximos. */
    private static boolean waterBubble(ServerPlayer player, PlayerClassData data, long now, int lvl) {
        ServerLevel level = player.serverLevel();
        int amplifier = Math.min(1 + lvl / 15, 6);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, amplifier));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
        player.clearFire();
        data.setBubbleEnd(now + 100);

        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(4.0), e -> e != player && e.isAlive());
        for (LivingEntity e : near) {
            e.knockback(0.8, player.getX() - e.getX(), player.getZ() - e.getZ());
            e.clearFire();
        }
        Elements.douse(level, player, player.position(), 3.0);

        Vec3 c = player.position().add(0, 1.0, 0);
        Effects.sphere(level, c, 1.6, 40, ParticleTypes.BUBBLE);
        Effects.sphere(level, c, 1.7, 30, Effects.WATER_DUST);
        Effects.burst(level, c, ModParticles.WATER_PUFF.get(), 20, 1.0, 0.04);
        Effects.shockwave(level, player.position().add(0, 0.3, 0), 3.0, 24, ParticleTypes.SPLASH);
        Effects.burst(level, c, ParticleTypes.BUBBLE_POP, 15, 1.0, 0.05);
        sound(level, player.position(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0F, 0.8F);
        sound(level, player.position(), SoundEvents.PLAYER_SPLASH, 0.8F, 1.2F);
        return true;
    }

    /** Super velocidade: efeito de velocidade forte e municao eletrica na pistola. */
    private static boolean overcharge(ServerPlayer player, PlayerClassData data, long now, int lvl) {
        ServerLevel level = player.serverLevel();
        int duration = Math.min(200 + lvl * 4, 600);
        int amplifier = Math.min(1 + lvl / 15, 3);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, amplifier));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, duration, Math.min(amplifier, 2)));
        data.setOverchargeEnd(now + duration);

        Vec3 c = player.position().add(0, 1.0, 0);
        for (int i = 0; i < 6; i++) {
            double a = 2 * Math.PI * i / 6 + level.random.nextDouble();
            Vec3 outer = c.add(Math.cos(a) * 2.6, (level.random.nextDouble() - 0.3) * 1.5, Math.sin(a) * 2.6);
            Effects.lightning(level, outer, c, 0.5);
        }
        Effects.ring(level, player.position().add(0, 0.1, 0), 2.0, 30, Effects.LIGHTNING_DUST);
        Effects.burst(level, c, ParticleTypes.ELECTRIC_SPARK, 40, 0.7, 0.4);
        sound(level, player.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7F, 1.8F);
        sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.8F, 1.8F);
        message(player, "Sobrecarga! Velocidade extrema e muni\u00e7\u00e3o el\u00e9trica por " + (duration / 20) + "s");
        return true;
    }

    /** Onda gigante: arrasta inimigos, derruba blocos fracos e cresce com o nivel. */
    private static boolean tidalWave(ServerPlayer player, double mult, int lvl) {
        WaveBalls.launch(player, mult, lvl); // agora sao bolas de agua gigantes que quicam
        if (true) {
            return true;
        }
        ServerLevel level = player.serverLevel();
        Vec3 dir = flatDirection(player);
        Vec3 right = new Vec3(-dir.z, 0, dir.x);
        double length = Math.min(10.0 + lvl * 0.15, 18.0);
        int halfWidth = (int) Math.min(3 + lvl * 0.05, 6);
        double power = LevelManager.destructionPower(lvl) * 0.5;
        Vec3 origin = player.position();
        int[] debris = {DestructionHelper.DEBRIS_BUDGET};

        // Destroi blocos fracos e para quando a onda bate em algo que nao quebra
        double reach = length;
        for (int d = 1; d <= (int) length; d++) {
            for (int w = -halfWidth; w <= halfWidth; w++) {
                for (int h = 0; h <= 2; h++) {
                    Vec3 p = origin.add(dir.scale(d)).add(right.scale(w)).add(0, h, 0);
                    DestructionHelper.tryDestroy(level, BlockPos.containing(p), player, power, debris);
                }
            }
            BlockPos feet = BlockPos.containing(origin.add(dir.scale(d)));
            BlockPos head = feet.above();
            if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    || !level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
                reach = d;
                break;
            }
        }

        // Dano e empurrao em quem estiver na faixa da onda
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(reach + halfWidth), e -> e != player && e.isAlive());
        for (LivingEntity e : targets) {
            Vec3 rel = e.position().subtract(origin);
            double along = rel.dot(dir);
            double side = rel.dot(right);
            if (along < 0 || along > reach + 1 || Math.abs(side) > halfWidth + 1 || Math.abs(rel.y) > 3) {
                continue;
            }
            e.hurt(player.damageSources().playerAttack(player), (float) (8.0 * mult));
            e.clearFire();
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 1.4, 0.45, dir.z * 1.4));
            e.hurtMarked = true;
        }

        // Visual: parede de agua avancando (particulas proprias, grandes e brilhantes)
        Effects.waveWall(level, origin, dir, right, reach, halfWidth);
        for (double dd = 2.0; dd <= reach; dd += 3.0) {
            Elements.douse(level, player, origin.add(dir.scale(dd)), Math.min(halfWidth, 3.0));
        }
        Effects.burst(level, origin.add(dir.scale(1.0)).add(0, 0.5, 0), ParticleTypes.SPLASH, 40, 0.8, 0.3);
        sound(level, origin, SoundEvents.GENERIC_SPLASH, 1.6F, 0.6F);
        sound(level, origin, SoundEvents.PLAYER_SPLASH, 1.2F, 0.7F);
        return true;
    }

    /** Raio visual (sem dano proprio e sem fogo): o dano e controlado pela habilidade. */
    static void strike(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    // ------------------------------------------------------------ AUXILIARES

    /** Direcao horizontal para onde o jogador esta olhando. */
    private static Vec3 flatDirection(ServerPlayer player) {
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void message(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }
}
