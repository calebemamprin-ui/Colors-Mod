package com.colors.combat;

import com.colors.capability.PlayerClassData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Carga da Absorcao do Green: quanto mais dano absorvido, mais forte o proximo ataque. Ao acertar, a Absorcao acaba. */
public class Absorb {
    public static boolean charged(ServerPlayer player, PlayerClassData data) {
        return data != null && player.level().getGameTime() < data.getAbsorbEnd() && data.getAbsorbCharge() > 0;
    }

    /** Multiplicador do proximo ataque (de x1 ate cerca de x3,4 com a carga maxima). */
    public static double boost(PlayerClassData data) {
        return 1.0 + Math.min(data.getAbsorbCharge(), 60.0F) / 25.0;
    }

    /** Libera a carga: a Absorcao acaba e o poder volta a zero. */
    public static void spend(ServerPlayer player, PlayerClassData data, Vec3 at) {
        double size = 1.0 + data.getAbsorbCharge() / 30.0;
        data.setAbsorbEnd(0);
        data.setAbsorbCharge(0);
        ServerLevel level = player.serverLevel();
        Effects.sphere(level, at, 1.5 * size, 40, Effects.WIND_DUST);
        Effects.shockwave(level, at, 2.0 * size, 30, ParticleTypes.CLOUD);
        Effects.burst(level, at, ParticleTypes.CLOUD, 20, 0.6 * size, 0.15);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }
}
