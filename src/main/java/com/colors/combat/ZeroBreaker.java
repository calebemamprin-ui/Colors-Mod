package com.colors.combat;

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
 * ZERO BREAKER: um "critico" raro dos ataques fisicos (por enquanto, os socos M1 do modo combate; nao vale para magia).
 * Chance base 0,2%, sobe 0,1% por soco acertado (maximo 5%) e volta ao normal depois de 10s sem socar.
 * Red e Green tem 1,5x de chance; com o efeito Zero Taker a chance triplica.
 * Triplica o dano, joga o alvo longe e da ao jogador o efeito Zero Taker por 4 minutos.
 */
public class ZeroBreaker {

    public static double chance(ServerPlayer player, PlayerClassData d) {
        double c = Math.min(0.002 + d.getZbBonus(), 0.05);
        PlayerClass pc = d.getPlayerClass();
        if (pc == PlayerClass.RED || pc == PlayerClass.GREEN) {
            c *= 1.5;
        }
        if (player.hasEffect(ModEffects.ZERO_TAKER.get())) {
            c *= 3.0;
        }
        return Math.min(c, 0.25);
    }

    public static boolean roll(ServerPlayer player, PlayerClassData d) {
        return player.getRandom().nextDouble() < chance(player, d);
    }

    public static void onPunchLanded(PlayerClassData d) {
        d.setZbBonus(Math.min(0.048F, d.getZbBonus() + 0.001F));
    }

    /** Cor da origem: vermelho, azul ou verde (as outras origens usam vermelho por enquanto). */
    private static String colorOf(PlayerClass pc) {
        return pc == PlayerClass.BLUE ? "blue" : pc == PlayerClass.GREEN ? "green" : "red";
    }

    public static void trigger(ServerPlayer player, LivingEntity target, PlayerClassData d) {
        ServerLevel level = player.serverLevel();
        String c = colorOf(d.getPlayerClass());
        d.setZbBonus(0);
        player.addEffect(new MobEffectInstance(ModEffects.ZERO_TAKER.get(), 4800, 0, false, true, true));

        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 base = player.position();
        ParticleOptions shard = ModParticles.ZB.get("shard_" + c).get();
        ParticleOptions ring = ModParticles.ZB.get("ring_" + c).get();
        ParticleOptions color = c.equals("blue") ? Effects.BLUE_DUST : c.equals("green") ? Effects.GREEN_DUST : Effects.RED_DUST;

        // flash e estilhacos de vidro
        for (int i = 0; i < 3; i++) {
            level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + i * 0.3, pos.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.FLASH, base.x, base.y + 1.0, base.z, 1, 0, 0, 0, 0);
        level.sendParticles(shard, pos.x, pos.y, pos.z, 45, 0.6, 0.6, 0.6, 0.7);
        level.sendParticles(shard, base.x, base.y + 1.0, base.z, 25, 0.5, 0.8, 0.5, 0.5);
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
        // blocos perto se levantam e depois caem
        Elements.lift(level, player, base, 8.0, 14, 6.0, 1.0);

        level.playSound(null, base.x, base.y, base.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.7F);
        level.playSound(null, base.x, base.y, base.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.8F);
        player.displayClientMessage(Component.literal("ZERO BREAKER!").withStyle(ChatFormatting.BOLD,
                c.equals("blue") ? ChatFormatting.BLUE : c.equals("green") ? ChatFormatting.GREEN : ChatFormatting.RED), true);

        // knockback gigante (1 tick depois, para nao ser reduzido pelo combo)
        float yaw = player.getYRot() * ((float) Math.PI / 180F);
        Scheduler.repeat(level, 1, k -> {
            target.knockback(4.0F, Math.sin(yaw), -Math.cos(yaw));
            Vec3 m = target.getDeltaMovement();
            target.setDeltaMovement(m.x, Math.max(m.y, 0.9), m.z);
            target.hurtMarked = true;
            return false;
        });
    }
}
