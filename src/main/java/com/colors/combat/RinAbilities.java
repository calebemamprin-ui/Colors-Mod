package com.colors.combat;

import com.colors.ClassManager;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.data.Ability;
import com.colors.data.PlayerClass;
import com.colors.network.CooldownPacket;
import com.colors.network.ModNetwork;
import com.colors.network.OpenRinMenuPacket;
import com.colors.network.RinMarkPacket;
import com.colors.network.RinMarksPacket;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Rin: localizar qualquer coisa.
 * 1) Localizar: menu para escolher estrutura, bioma ou jogador; marca onde fica (seta + coordenadas na tela).
 * 2) Ponto Fraco: marca todos ao redor (so o Rin ve); golpes do Rin neles causam 2x de dano.
 * 3) Ponto Fraco do Chao: marca o chao; bater nele (M1 no modo combate) faz o chao inteiro explodir.
 * 4) Olhar do Zero: marca os alvos; a chance de Zero Breaker contra eles aumenta muito.
 */
public class RinAbilities {

    static boolean menu(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, new OpenRinMenuPacket());
        return false; // o custo so e cobrado quando o Rin escolhe algo e o alvo e encontrado
    }

    /** Escolha feita no menu: category 0 = estrutura, 1 = bioma, 2 = jogador. */
    public static void locateSelect(ServerPlayer player, int category, String key, String label) {
        PlayerClassData d = ClassManager.getData(player);
        if (d == null || d.getPlayerClass() != PlayerClass.RIN) {
            return;
        }
        Ability ability = Ability.RIN_LOCATE;
        long now = player.level().getGameTime();
        if (now < d.getCooldownEnd(ability.ordinal()) || d.getEnergy() < ability.cost) {
            player.displayClientMessage(Component.literal("Localizar indispon\u00edvel agora (recarga ou Pulse)."), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        BlockPos found = null;
        if (category == 0) {
            ResourceKey<Structure> sk = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("minecraft", key));
            Optional<Holder.Reference<Structure>> holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(sk);
            if (holder.isPresent()) {
                Pair<BlockPos, Holder<Structure>> r = level.getChunkSource().getGenerator()
                        .findNearestMapStructure(level, HolderSet.direct(holder.get()), origin, 100, false);
                if (r != null) {
                    found = r.getFirst();
                }
            }
        } else if (category == 1) {
            ResourceKey<Biome> bk = ResourceKey.create(Registries.BIOME, new ResourceLocation("minecraft", key));
            Pair<BlockPos, Holder<Biome>> r = level.findClosestBiome3d(h -> h.is(bk), origin, 2500, 32, 64);
            if (r != null) {
                found = r.getFirst();
            }
        } else {
            ServerPlayer target = level.getServer().getPlayerList().getPlayerByName(key);
            if (target != null && target != player && target.level() == level) {
                found = target.blockPosition();
            }
        }
        if (found == null) {
            player.displayClientMessage(Component.literal("N\u00e3o encontrei " + label + " (nesta dimens\u00e3o / alcance)."), true);
            return;
        }
        d.setEnergy(d.getEnergy() - ability.cost);
        d.setCooldownEnd(ability.ordinal(), now + ability.cooldown);
        ModNetwork.sendToPlayer(player, new CooldownPacket(ability.ordinal(), ability.cooldown));
        ClassManager.sync(player);
        ModNetwork.sendToPlayer(player, new RinMarkPacket(found.getX(), found.getZ(), label));
        player.sendSystemMessage(Component.literal("Rin localizou " + label + " em X: " + found.getX() + "  Z: " + found.getZ()));
        level.sendParticles(Effects.YELLOW_DUST, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.8, 1.0, 0.8, 0.0);
    }

    static boolean weak(ServerPlayer player, PlayerClassData d, long now, int lvl) {
        return markEntities(player, d, now, lvl, 1);
    }

    static boolean zero(ServerPlayer player, PlayerClassData d, long now, int lvl) {
        return markEntities(player, d, now, lvl, 2);
    }

    /** Marca as criaturas ao redor; so o Rin ve as marcas (particulas enviadas so para o cliente dele). */
    private static boolean markEntities(ServerPlayer player, PlayerClassData d, long now, int lvl, int type) {
        ServerLevel level = player.serverLevel();
        double radius = Math.min(18.0 + lvl * 0.3, 35.0);
        int duration = Math.min(200 + lvl * 2, 400);
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && e.isAlive() && !e.isSpectator());
        if (list.isEmpty()) {
            player.displayClientMessage(Component.literal("Nenhum alvo por perto."), true);
            return false;
        }
        list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        int n = Math.min(list.size(), 60);
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) {
            ids[i] = list.get(i).getId();
            d.mark(list.get(i).getUUID(), now + duration, type);
        }
        ModNetwork.sendToPlayer(player, new RinMarksPacket(type, ids, 0, 0, 0, 0, duration));
        Effects.ring(level, player.position().add(0, 0.1, 0), 2.5, 24, Effects.YELLOW_DUST);
        sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.8F, type == 1 ? 1.8F : 0.8F);
        player.displayClientMessage(Component.literal(type == 1 ? "Pontos fracos marcados!" : "Alvos do Zero marcados!"), true);
        return true;
    }

    static boolean ground(ServerPlayer player, PlayerClassData d, long now, int lvl) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult bh = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(30.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (bh.getType() == HitResult.Type.MISS) {
            player.displayClientMessage(Component.literal("Mire em um bloco!"), true);
            return false;
        }
        BlockPos c = bh.getBlockPos();
        int radius = Math.min(6 + lvl / 8, 12);
        int duration = 240;
        d.setGroundCenter(c);
        d.setGroundRadius(radius);
        d.setGroundEnd(now + duration);
        ModNetwork.sendToPlayer(player, new RinMarksPacket(3, new int[0], c.getX(), c.getY(), c.getZ(), radius, duration));
        sound(level, player.position(), SoundEvents.BEACON_ACTIVATE, 0.8F, 1.3F);
        player.displayClientMessage(Component.literal("Ponto fraco do ch\u00e3o marcado: bata nele!"), true);
        return true;
    }

    /** Chamado quando o Rin soca sem acertar criatura: se mirar no chao marcado, ele explode. */
    public static boolean tryDetonateGround(ServerPlayer player, PlayerClassData d) {
        long now = player.level().getGameTime();
        if (d.getPlayerClass() != PlayerClass.RIN || now >= d.getGroundEnd() || d.getGroundCenter() == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult bh = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(5.0)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (bh.getType() == HitResult.Type.MISS) {
            return false;
        }
        BlockPos c = d.getGroundCenter();
        BlockPos hit = bh.getBlockPos();
        if (Math.hypot(hit.getX() - c.getX(), hit.getZ() - c.getZ()) > d.getGroundRadius() + 1) {
            return false;
        }
        d.setGroundEnd(0);
        groundExplosion(level, player, Vec3.atCenterOf(c), d.getGroundRadius(), LevelManager.powerMultiplier(d.getLevel()), d.getLevel());
        return true;
    }

    private static void groundExplosion(ServerLevel level, ServerPlayer player, Vec3 at, double radius, double mult, int lvl) {
        double power = LevelManager.destructionPower(lvl) * 3.0 + 3.0;
        DestructionHelper.destroySphere(level, player, at, radius * 0.8, power);
        Elements.lift(level, player, at, radius, 20, power, 1.2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 2.0, 6.0, radius + 2.0),
                e -> e != player && e.isAlive())) {
            Vec3 push = e.position().subtract(at);
            Vec3 out = push.horizontalDistanceSqr() > 1.0E-4 ? new Vec3(push.x, 0, push.z).normalize().scale(0.5) : Vec3.ZERO;
            e.hurt(player.damageSources().playerAttack(player), (float) (16.0 * mult));
            e.setDeltaMovement(out.x, 1.1, out.z);
            e.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x + radius * 0.5, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x - radius * 0.5, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1.0, at.z, 1, 0, 0, 0, 0);
        Effects.shockwave(level, at.add(0, 0.3, 0), radius, 48, Effects.YELLOW_DUST);
        Effects.shockwave(level, at.add(0, 0.6, 0), radius * 1.3, 56, ParticleTypes.END_ROD);
        Effects.sphere(level, at.add(0, 1.0, 0), radius * 0.6, 40, Effects.YELLOW_DUST);
        Effects.burst(level, at, ParticleTypes.ELECTRIC_SPARK, 80, radius * 0.5, 0.4);
        Effects.burst(level, at, ParticleTypes.CAMPFIRE_COSY_SMOKE, 40, radius * 0.5, 0.05);
        sound(level, at, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.8F);
        sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0F, 1.6F);
    }

    private static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
