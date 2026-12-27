package com.colors.combat;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Efeitos visuais (particulas) reutilizados pelas habilidades. Roda so no servidor. */
public class Effects {
    // Poeira que muda de laranja para vermelho escuro (parece brasa)
    public static final ParticleOptions FIRE_DUST = new DustColorTransitionOptions(
            new Vector3f(1.0F, 0.55F, 0.1F), new Vector3f(0.6F, 0.0F, 0.0F), 1.4F);
    public static final ParticleOptions RED_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.05F, 0.05F), 1.2F);
    // Poeira rosada para cura
    public static final ParticleOptions HEAL_DUST = new DustColorTransitionOptions(
            new Vector3f(1.0F, 0.35F, 0.45F), new Vector3f(1.0F, 0.9F, 0.9F), 1.2F);

    /** Dois vetores perpendiculares a direcao informada. */
    public static Vec3[] basis(Vec3 dir) {
        Vec3 ref = Math.abs(dir.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 v = dir.cross(u).normalize();
        return new Vec3[]{u, v};
    }

    /** Raio de fogo: nucleo de chamas com duas espirais de brasa em volta. */
    public static void beam(ServerLevel level, Vec3 from, Vec3 to, double thickness) {
        Vec3 diff = to.subtract(from);
        double length = diff.length();
        if (length < 0.1) {
            return;
        }
        Vec3 dir = diff.scale(1.0 / length);
        Vec3[] b = basis(dir);
        double step = 0.5;
        int n = (int) (length / step);
        for (int i = 0; i <= n; i++) {
            Vec3 c = from.add(dir.scale(i * step));
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 1, 0.03, 0.03, 0.03, 0.0);
            double angle = i * 0.8;
            for (int s = 0; s < 2; s++) {
                double a = angle + s * Math.PI;
                Vec3 p = c.add(b[0].scale(Math.cos(a) * thickness)).add(b[1].scale(Math.sin(a) * thickness));
                level.sendParticles(FIRE_DUST, p.x, p.y, p.z, 1, 0, 0, 0, 0.0);
            }
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, c.x, c.y, c.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }
    }

    public static void ring(ServerLevel level, Vec3 c, double radius, int points, ParticleOptions particle) {
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            level.sendParticles(particle, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius,
                    1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    /** Onda de choque: particulas saem do centro e se espalham para fora. */
    public static void shockwave(ServerLevel level, Vec3 c, double radius, int points, ParticleOptions particle) {
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            level.sendParticles(particle, c.x + cos * radius * 0.3, c.y, c.z + sin * radius * 0.3,
                    0, cos, 0.05, sin, 0.12 + radius * 0.05);
        }
    }

    public static void burst(ServerLevel level, Vec3 c, ParticleOptions particle, int count, double spread, double speed) {
        level.sendParticles(particle, c.x, c.y, c.z, count, spread, spread, spread, speed);
    }

    public static void pillar(ServerLevel level, Vec3 base, double height) {
        for (double h = 0; h <= height; h += 0.6) {
            level.sendParticles(ParticleTypes.FLAME, base.x, base.y + h, base.z, 4, 0.25, 0.05, 0.25, 0.02);
            if (((int) (h / 0.6)) % 2 == 0) {
                level.sendParticles(FIRE_DUST, base.x, base.y + h, base.z, 2, 0.3, 0.05, 0.3, 0.0);
            }
        }
    }

    /** Espiral subindo em volta do ponto base. */
    public static void spiral(ServerLevel level, Vec3 base, double radius, double height, double turns,
                              int steps, ParticleOptions particle, double phase) {
        for (int i = 0; i < steps; i++) {
            double t = (double) i / steps;
            double a = phase + t * turns * 2 * Math.PI;
            level.sendParticles(particle, base.x + Math.cos(a) * radius, base.y + t * height,
                    base.z + Math.sin(a) * radius, 1, 0, 0, 0, 0.0);
        }
    }

    /** Impacto do Raio de Fogo. */
    public static void impact(ServerLevel level, Vec3 pos, double radius) {
        level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        burst(level, pos, ParticleTypes.FLAME, (int) (15 + radius * 8), radius * 0.4, 0.15);
        burst(level, pos, FIRE_DUST, (int) (10 + radius * 6), radius * 0.4, 0.1);
        burst(level, pos, ParticleTypes.LAVA, 8, radius * 0.3, 0.0);
        burst(level, pos, ParticleTypes.SMOKE, 10, radius * 0.3, 0.05);
        shockwave(level, pos.add(0, 0.2, 0), radius, (int) (radius * 8) + 8, ParticleTypes.FLAME);
    }
}
