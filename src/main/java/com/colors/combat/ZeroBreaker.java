package com.colors.combat;

import com.colors.ClassManager;
import com.colors.EnergyManager;
import com.colors.LevelManager;
import com.colors.ModEffects;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import com.colors.particle.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * ZERO BREAKER: um "critico" raro dos ataques fisicos (por enquanto os socos M1 do modo combate; nao vale para magia).
 * Chance base 0,2%, sobe 0,1% por soco acertado (maximo 5%), volta ao normal apos 10s sem socar. Red e Green: x1,5.
 * Acertar um: dano x3, alvo e jogado longe, destroi muita coisa na frente, devolve energia e vida e sobe 1 nivel do Zero State.
 * Zero State (nivel L, 1 a 255): chance x(1 + 2*raiz(L)), garantido no 255; forca do proximo Zero Breaker +5% por nivel;
 * regeneracao de energia +10% por nivel; habilidades custam 2% menos por nivel (minimo 20% do custo).
 */
public class ZeroBreaker {

    public static int stateLevel(ServerPlayer p) {
        MobEffectInstance i = p.getEffect(ModEffects.ZERO_STATE.get());
        return i == null ? 0 : i.getAmplifier() + 1;
    }

    public static double powerMultiplier(ServerPlayer p) {
        return Math.min(1.0 + 0.05 * stateLevel(p), 6.0);
    }

    public static double costMultiplier(ServerPlayer p) {
        return Math.max(0.2, 1.0 - 0.02 * stateLevel(p));
    }

    public static double regenMultiplier(ServerPlayer p) {
        return Math.min(1.0 + 0.1 * stateLevel(p), 6.0);
    }

    public static double chance(ServerPlayer player, PlayerClassData d) {
        double c = Math.min(0.002 + d.getZbBonus(), 0.05);
        PlayerClass pc = d.getPlayerClass();
        if (pc == PlayerClass.RED || pc == PlayerClass.GREEN) {
            c *= 1.5;
        }
        int level = stateLevel(player);
        if (level > 0) {
            c = Math.max(c * (1.0 + 2.0 * Math.sqrt(level)), Math.pow(level / 255.0, 2));
        }
        return Math.min(c, 1.0);
    }

    public static boolean roll(ServerPlayer player, PlayerClassData d) {
        return player.getRandom().nextDouble() < chance(player, d);
    }

    /** Contra alvo marcado com o Olhar do Zero (Rin), a chance sobe muito (x10, minimo 25%). */
    public static boolean roll(ServerPlayer player, PlayerClassData d, LivingEntity target) {
        double c = chance(player, d);
        if (target != null && d.markType(target.getUUID(), player.level().getGameTime()) == 2) {
            c = Math.min(1.0, Math.max(c * 10.0, 0.25));
        }
        return player.getRandom().nextDouble() < c;
    }

    public static void onPunchLanded(PlayerClassData d) {
        d.setZbBonus(Math.min(0.048F, d.getZbBonus() + 0.001F));
    }

    private static String colorOf(PlayerClass pc) {
        return pc == PlayerClass.BLUE ? "blue" : pc == PlayerClass.GREEN ? "green" : pc == PlayerClass.JET_HUMAN ? "cyan"
                : pc == PlayerClass.BYN ? "darkblue" : pc == PlayerClass.RIN ? "yellow" : "red";
    }

    public static void trigger(ServerPlayer player, LivingEntity target, PlayerClassData d) {
        ServerLevel level = player.serverLevel();
        String c = colorOf(d.getPlayerClass());
        double power = powerMultiplier(player);
        int newLevel = Math.min(255, stateLevel(player) + 1);
        d.setZbBonus(0);
        player.addEffect(new MobEffectInstance(ModEffects.ZERO_STATE.get(), 4800, newLevel - 1, false, true, true));

        // recompensa: energia e vida
        if (d.getPlayerClass().hasEnergy()) {
            d.setEnergy(Math.min(EnergyManager.maxEnergy(d), d.getEnergy() + EnergyManager.maxEnergy(d) * 0.25F));
        }
        player.heal(6.0F);
        ClassManager.sync(player);

        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 base = player.position();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        ParticleOptions shard = ModParticles.ZB.get("shard_" + c).get();
        ParticleOptions ring = ModParticles.ZB.get("ring_" + c).get();
        ParticleOptions splat = ModParticles.ZB.get("splat_" + c).get();
        ParticleOptions color = Effects.dustForColor(c);

        // destruicao: esfera no alvo + tunel na frente (paredes entre voce e o inimigo caem)
        double breakPower = LevelManager.destructionPower(d.getLevel()) * 3.0 + 3.0;
        DestructionHelper.destroySphere(level, player, pos, 4.5, breakPower);
        for (int i = 1; i <= 10; i++) {
            DestructionHelper.destroySphere(level, player, eye.add(look.scale(i)), 1.8, breakPower);
        }

        // flash, raios que ficam parados (splat), estilhacos que voam e aneis
        for (int i = 0; i < 3; i++) {
            level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + i * 0.3, pos.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.FLASH, base.x, base.y + 1.0, base.z, 1, 0, 0, 0, 0);
        level.sendParticles(splat, pos.x, pos.y, pos.z, 6, 1.4, 1.2, 1.4, 0.0);
        level.sendParticles(splat, base.x, base.y + 1.0, base.z, 4, 1.0, 0.8, 1.0, 0.0);
        level.sendParticles(shard, pos.x, pos.y, pos.z, 30, 0.6, 0.6, 0.6, 0.7);
        level.sendParticles(shard, base.x, base.y + 1.0, base.z, 20, 0.5, 0.8, 0.5, 0.5);
        level.sendParticles(ring, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ring, base.x, base.y + 0.2, base.z, 1, 0, 0, 0, 0);

        // pilares de raios em volta do jogador (cor da origem + preto)
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8 + level.random.nextDouble() * 0.4;
            double r = 3.0 + level.random.nextDouble() * 4.0;
            Vec3 bottom = base.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            Effects.colorLightning(level, bottom.add(0, 22, 0), bottom, 0.9, color, Effects.BLACK_DUST);
        }
        for (int i = 0; i < 3; i++) {
            double a = level.random.nextDouble() * 2 * Math.PI;
            double r = 3.0 + level.random.nextDouble() * 5.0;
            AbilityHandler.strike(level, base.add(Math.cos(a) * r, 0, Math.sin(a) * r));
        }
        Elements.lift(level, player, base, 8.0, 14, 6.0, 1.0);

        level.playSound(null, base.x, base.y, base.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.7F);
        level.playSound(null, base.x, base.y, base.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.8F);
        player.displayClientMessage(Component.literal("ZERO BREAKER!  (Zero State " + newLevel + ")").withStyle(ChatFormatting.BOLD,
                Effects.formatForColor(c)), true);

        // knockback gigante (1 tick depois, para o combo nao reduzir)
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        float strength = (float) Math.min(4.0 * power, 12.0);
        Scheduler.repeat(level, 1, k -> {
            target.knockback(strength, Math.sin(yaw), -Math.cos(yaw));
            Vec3 m = target.getDeltaMovement();
            target.setDeltaMovement(m.x, Math.max(m.y, 0.9), m.z);
            target.hurtMarked = true;
            return false;
        });
    }
}
