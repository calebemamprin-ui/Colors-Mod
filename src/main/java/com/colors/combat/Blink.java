package com.colors.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Teleporte na mira: o destino e o ponto para onde a camera aponta (ate o alcance maximo). */
public class Blink {

    /** Retorna a posicao dos pes do destino, ou null se nao houver nenhum espaco livre. */
    public static Vec3 spot(ServerPlayer player, double range) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Targeting.Hit hit = Targeting.trace(player, range);
        double dist = hit != null ? Math.max(0.0, hit.pos().distanceTo(eye) - 0.4) : range;
        double[] drops = {1.62, 1.2, 0.8, 0.4, 0.0}; // tenta manter os olhos na mira; se nao couber, fica mais "em pe" no ponto
        for (double t = dist; t >= 0.5; t -= 0.25) {
            Vec3 p = eye.add(look.scale(t));
            for (double drop : drops) {
                Vec3 feet = p.subtract(0, drop, 0);
                if (level.noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())))) {
                    return feet;
                }
            }
        }
        return null;
    }
}
