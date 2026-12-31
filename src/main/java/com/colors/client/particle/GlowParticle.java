
package com.colors.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Particula brilhante generica do mod: sempre iluminada, translucida e some devagar.
 * growth = 0: encolhe um pouco; growth > 0: cresce ate (0,25 + growth) vezes o tamanho.
 */
public class GlowParticle extends TextureSheetParticle {
    private final float growth;
    private final float spin;

    protected GlowParticle(ClientLevel level, double x, double y, double z,
                           double xd, double yd, double zd,
                           SpriteSet sprites, float size, int life,
                           float gravity, float friction, float growth,
                           boolean randomRoll) {
        super(level, x, y, z);

        this.xd = xd;
        this.yd = yd;
        this.zd = zd;

        this.growth = growth;
        this.quadSize = size * (0.8F + this.random.nextFloat() * 0.4F);
        this.lifetime = life + this.random.nextInt(Math.max(1, life / 3));
        this.gravity = gravity;
        this.friction = friction;
        this.hasPhysics = false;
        this.alpha = 0.95F;

        this.pickSprite(sprites);

        if (randomRoll) {
            this.roll = this.oRoll =
                    this.random.nextFloat() * (float) (2 * Math.PI);

            this.spin = gravity > 0
                    ? (this.random.nextFloat() - 0.5F) * 0.3F
                    : 0.0F;
        } else {
            this.spin = 0.0F;
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();

        this.oRoll = this.roll;
        this.roll += this.spin;

        float t = (float) this.age / (float) this.lifetime;
        this.alpha = Math.max(0.0F, 0.95F * (1.0F - t * t));
    }

    @Override
    public float getQuadSize(float partialTicks) {
        float t = ((float) this.age + partialTicks) / (float) this.lifetime;

        return growth > 0
                ? this.quadSize * (0.25F + growth * t)
                : this.quadSize * (1.0F - 0.35F * t);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float size;
        private final int life;
        private final float gravity;
        private final float friction;
        private final float growth;
        private final boolean randomRoll;

        // Construtor original: 5 argumentos
        public Provider(SpriteSet sprites, float size, int life,
                        float gravity, float friction) {
            this(sprites, size, life, gravity, friction, 0.0F, false);
        }

        // Construtor com crescimento: 6 argumentos
        public Provider(SpriteSet sprites, float size, int life,
                        float gravity, float friction, float growth) {
            this(sprites, size, life, gravity, friction, growth, false);
        }

        // Novo construtor: 7 argumentos
        public Provider(SpriteSet sprites, float size, int life,
                        float gravity, float friction, float growth,
                        boolean randomRoll) {
            this.sprites = sprites;
            this.size = size;
            this.life = life;
            this.gravity = gravity;
            this.friction = friction;
            this.growth = growth;
            this.randomRoll = randomRoll;
        }

        @Override
        public Particle createParticle(SimpleParticleType type,
                                       ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new GlowParticle(
                    level, x, y, z,
                    xSpeed, ySpeed, zSpeed,
                    sprites, size, life,
                    gravity, friction, growth, randomRoll
            );
        }
    }
}

