package com.colors.combat;

import com.colors.ClassManager;
import net.minecraft.ChatFormatting;
import com.colors.data.PlayerClass;
import com.colors.particle.ModParticles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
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

    public static final ParticleOptions WHITE_DUST = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.0F);
    public static final ParticleOptions BLUE_DUST = new DustParticleOptions(new Vector3f(0.1F, 0.3F, 1.0F), 1.5F);
    public static final ParticleOptions GREEN_DUST = new DustParticleOptions(new Vector3f(0.1F, 0.9F, 0.2F), 1.5F);
    public static final ParticleOptions CYAN_DUST = new DustParticleOptions(new Vector3f(0.1F, 0.9F, 1.0F), 1.4F);
    public static final ParticleOptions DARKBLUE_DUST = new DustParticleOptions(new Vector3f(0.08F, 0.12F, 0.7F), 1.5F);
    public static final ParticleOptions YELLOW_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.15F), 1.4F);
    public static final ParticleOptions BLACK_DUST = new DustParticleOptions(new Vector3f(0.03F, 0.03F, 0.03F), 1.6F);

    // Vento (verde -> branco esverdeado)
    public static final ParticleOptions WIND_DUST = new DustColorTransitionOptions(
            new Vector3f(0.35F, 1.0F, 0.45F), new Vector3f(0.85F, 1.0F, 0.9F), 1.3F);

    // Agua (azul claro -> azul escuro)
    public static final ParticleOptions WATER_DUST = new DustColorTransitionOptions(
            new Vector3f(0.25F, 0.65F, 1.0F), new Vector3f(0.05F, 0.25F, 0.9F), 1.3F);
    // Raio (branco azulado -> azul)
    public static final ParticleOptions LIGHTNING_DUST = new DustColorTransitionOptions(
            new Vector3f(0.85F, 0.95F, 1.0F), new Vector3f(0.25F, 0.45F, 1.0F), 1.1F);
    // Rastro das balas da pistola
    public static final ParticleOptions GUN_DUST = new DustParticleOptions(new Vector3f(0.6F, 0.85F, 1.0F), 0.7F);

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
            level.sendParticles(ModParticles.FIRE_PUFF.get(), c.x, c.y, c.z, 1, 0.06, 0.06, 0.06, 0.0);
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
            level.sendParticles(ModParticles.FIRE_PUFF.get(), base.x, base.y + h, base.z, 1, 0.3, 0.05, 0.3, 0.02);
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
        burst(level, pos, ModParticles.FIRE_BIG.get(), (int) (4 + radius * 2), radius * 0.4, 0.08);
        burst(level, pos, ModParticles.FIRE_PUFF.get(), (int) (10 + radius * 5), radius * 0.5, 0.12);
        burst(level, pos, ParticleTypes.FLAME, (int) (15 + radius * 8), radius * 0.4, 0.15);
        burst(level, pos, FIRE_DUST, (int) (10 + radius * 6), radius * 0.4, 0.1);
        burst(level, pos, ParticleTypes.LAVA, 8, radius * 0.3, 0.0);
        burst(level, pos, ParticleTypes.SMOKE, 10, radius * 0.3, 0.05);
        shockwave(level, pos.add(0, 0.2, 0), radius, (int) (radius * 8) + 8, ParticleTypes.FLAME);
    }

    /** Jato de agua: espirais de agua, gotas e bolhas. */
    public static void waterBeam(ServerLevel level, Vec3 from, Vec3 to, double thickness) {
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
            level.sendParticles(ParticleTypes.SPLASH, c.x, c.y, c.z, 2, 0.05, 0.05, 0.05, 0.0);
            double angle = i * 0.7;
            for (int s = 0; s < 2; s++) {
                double a = angle + s * Math.PI;
                Vec3 p = c.add(b[0].scale(Math.cos(a) * thickness)).add(b[1].scale(Math.sin(a) * thickness));
                level.sendParticles(WATER_DUST, p.x, p.y, p.z, 1, 0, 0, 0, 0.0);
            }
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 1, 0.1, 0.1, 0.1, 0.0);
            }
        }
    }

    /** Impacto de agua. */
    public static void waterImpact(ServerLevel level, Vec3 pos, double radius) {
        burst(level, pos, ParticleTypes.SPLASH, (int) (25 + radius * 12), radius * 0.5, 0.2);
        burst(level, pos, ModParticles.WATER_BLOB.get(), (int) (15 + radius * 8), radius * 0.5, 0.15);
        burst(level, pos, ModParticles.FOAM.get(), 5, radius * 0.4, 0.04);
        burst(level, pos, ModParticles.WATER_PUFF.get(), (int) (6 + radius * 3), radius * 0.5, 0.1);
        burst(level, pos, WATER_DUST, (int) (15 + radius * 8), radius * 0.5, 0.1);
        burst(level, pos, ParticleTypes.BUBBLE_POP, 10, radius * 0.4, 0.05);
        burst(level, pos, ParticleTypes.CLOUD, 6, radius * 0.3, 0.03);
        shockwave(level, pos.add(0, 0.2, 0), radius, (int) (radius * 8) + 8, WATER_DUST);
    }

    /** Raio em zigue-zague entre dois pontos. */
    public static void lightning(ServerLevel level, Vec3 from, Vec3 to, double jag) {
        Vec3 diff = to.subtract(from);
        double len = diff.length();
        if (len < 0.1) {
            return;
        }
        Vec3 dir = diff.scale(1.0 / len);
        Vec3[] b = basis(dir);
        int segs = Math.max(2, (int) (len / 1.2));
        Vec3 prev = from;
        for (int i = 1; i <= segs; i++) {
            Vec3 next = from.add(dir.scale(len * i / segs));
            if (i < segs) {
                double a = level.random.nextDouble() * 2 * Math.PI;
                double r = jag * (0.4 + level.random.nextDouble() * 0.6);
                next = next.add(b[0].scale(Math.cos(a) * r)).add(b[1].scale(Math.sin(a) * r));
            }
            sparkLine(level, prev, next);
            prev = next;
        }
    }

    private static void sparkLine(ServerLevel level, Vec3 a, Vec3 b) {
        Vec3 diff = b.subtract(a);
        int steps = Math.max(1, (int) (diff.length() / 0.3));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.add(diff.scale((double) i / steps));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            if (i % 2 == 0) {
                level.sendParticles(LIGHTNING_DUST, p.x, p.y, p.z, 1, 0, 0, 0, 0.0);
            }
            if (i % 3 == 0) {
                level.sendParticles(ModParticles.SPARK.get(), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
        }
    }

    /** Esfera de particulas (bolha). */
    public static void sphere(ServerLevel level, Vec3 c, double radius, int points, ParticleOptions particle) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < points; i++) {
            double y = 1 - 2.0 * (i + 0.5) / points;
            double r = Math.sqrt(1 - y * y);
            double th = golden * i;
            level.sendParticles(particle, c.x + Math.cos(th) * r * radius, c.y + y * radius,
                    c.z + Math.sin(th) * r * radius, 1, 0, 0, 0, 0.0);
        }
    }

    /** Rastro fino das balas. */
    public static void tracer(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 diff = to.subtract(from);
        double len = diff.length();
        if (len < 0.5) {
            return;
        }
        Vec3 step = diff.normalize().scale(1.2);
        int n = (int) (len / 1.2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(step.scale(i));
            level.sendParticles(GUN_DUST, p.x, p.y, p.z, 1, 0, 0, 0, 0.0);
        }
    }

    /** Onda de Mare: a onda sobe ate a crista na frente, com espuma e respingos voando para a frente. */
    public static void waveWall(ServerLevel level, Vec3 origin, Vec3 dir, Vec3 right, double reach, double halfWidth) {
        for (double d = 1.0; d <= reach; d += 1.8) {
            double crest = 1.2 + 2.6 * (d / reach);   // mais alta na frente
            for (double w = -halfWidth; w <= halfWidth; w += 1.4) {
                double edge = 1.0 - 0.45 * Math.pow(Math.abs(w) / Math.max(halfWidth, 1.0), 2); // mais baixa nas pontas
                double h = crest * edge;
                Vec3 base = origin.add(dir.scale(d)).add(right.scale(w));
                for (double y = 0.4; y <= h; y += 1.2) {
                    level.sendParticles(ModParticles.WATER_WAVE.get(), base.x, base.y + y, base.z, 0,
                            dir.x, 0.04, dir.z, 0.3);
                }
                level.sendParticles(ModParticles.FOAM.get(), base.x, base.y + h + 0.2, base.z, 0, dir.x, 0.1, dir.z, 0.35);
                level.sendParticles(ParticleTypes.SPLASH, base.x + dir.x * 0.5, base.y + h + 0.4, base.z + dir.z * 0.5,
                        3, 0.3, 0.2, 0.3, 0.1);
            }
        }
    }

    public static boolean isSharp(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem;
    }

    /** Corte em arco (crescente) no alvo, na cor da origem do jogador. */
    public static void slash(ServerLevel level, ServerPlayer player, LivingEntity target, boolean big) {
        Vec3 look = player.getLookAngle();
        Vec3[] b = basis(look);
        Vec3 c = target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(look.scale(0.4));
        PlayerClass pc = ClassManager.getPlayerClass(player);
        ParticleOptions dust = pc == PlayerClass.RED ? RED_DUST : pc == PlayerClass.BLUE ? LIGHTNING_DUST
                : pc == PlayerClass.GREEN ? WIND_DUST : WHITE_DUST;
        double tilt = (level.random.nextDouble() - 0.5) * 1.2 + 0.6;
        double radius = big ? 1.5 : 1.1;
        for (int i = 0; i <= 14; i++) {
            double ang = (-1.0 + 2.0 * i / 14) * 1.1;
            double x = Math.sin(ang) * radius;
            double y = (Math.cos(ang) - 0.75) * radius;
            double rx = x * Math.cos(tilt) - y * Math.sin(tilt);
            double ry = x * Math.sin(tilt) + y * Math.cos(tilt);
            Vec3 p = c.add(b[0].scale(rx)).add(b[1].scale(ry));
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.05);
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x + look.x * 0.3, c.y, c.z + look.z * 0.3, 1, 0, 0, 0, 0);
    }

    public static ParticleOptions classDust(PlayerClass pc) {
        return pc == PlayerClass.RED ? RED_DUST : pc == PlayerClass.BLUE ? LIGHTNING_DUST
                : pc == PlayerClass.GREEN ? WIND_DUST : pc == PlayerClass.JET_HUMAN ? CYAN_DUST
                : pc == PlayerClass.BYN ? DARKBLUE_DUST : pc == PlayerClass.RIN ? YELLOW_DUST : WHITE_DUST;
    }

    /** Raio em zigue-zague feito de duas cores alternadas (ex.: cor da origem + preto). */
    public static void colorLightning(ServerLevel level, Vec3 from, Vec3 to, double jag, ParticleOptions c1, ParticleOptions c2) {
        Vec3 diff = to.subtract(from);
        double len = diff.length();
        if (len < 0.1) {
            return;
        }
        Vec3 dir = diff.scale(1.0 / len);
        Vec3[] b = basis(dir);
        int segs = Math.max(2, (int) (len / 1.5));
        Vec3 prev = from;
        for (int i = 1; i <= segs; i++) {
            Vec3 next = from.add(dir.scale(len * i / segs));
            if (i < segs) {
                double a = level.random.nextDouble() * 2 * Math.PI;
                double r = jag * (0.4 + level.random.nextDouble() * 0.6);
                next = next.add(b[0].scale(Math.cos(a) * r)).add(b[1].scale(Math.sin(a) * r));
            }
            Vec3 d2 = next.subtract(prev);
            int steps = Math.max(1, (int) (d2.length() / 0.5));
            for (int s = 0; s <= steps; s++) {
                Vec3 p = prev.add(d2.scale((double) s / steps));
                level.sendParticles(s % 2 == 0 ? c1 : c2, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
            prev = next;
        }
    }

    public static ParticleOptions dustForColor(String c) {
        switch (c) {
            case "blue": return BLUE_DUST;
            case "green": return GREEN_DUST;
            case "cyan": return CYAN_DUST;
            case "darkblue": return DARKBLUE_DUST;
            case "yellow": return YELLOW_DUST;
            default: return RED_DUST;
        }
    }

    public static ChatFormatting formatForColor(String c) {
        switch (c) {
            case "blue": return ChatFormatting.BLUE;
            case "green": return ChatFormatting.GREEN;
            case "cyan": return ChatFormatting.AQUA;
            case "darkblue": return ChatFormatting.DARK_BLUE;
            case "yellow": return ChatFormatting.YELLOW;
            default: return ChatFormatting.RED;
        }
    }
}
