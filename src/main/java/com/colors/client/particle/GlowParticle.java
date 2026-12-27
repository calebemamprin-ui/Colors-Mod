package com.colors.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Particula brilhante generica do mod: sempre iluminada (aparece bem ate de noite),
 * translucida, some devagar e encolhe um pouco. Cada tipo muda so tamanho, duracao, gravidade e atrito.
 */
public class GlowParticle extends TextureSheetParticle {

    protected GlowParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                           SpriteSet sprites, float size, int life, float gravity, float friction) {
        super(level, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.quadSize = size * (0.8F + this.random.nextFloat() * 0.4F);
        this.lifetime = life + this.random.nextInt(Math.max(1, life / 3));
        this.gravity = gravity;
        this.friction = friction;
        this.hasPhysics = false;
        this.alpha = 0.95F;
        this.pickSprite(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) this.age / (float) this.lifetime;
        this.alpha = Math.max(0.0F, 0.95F * (1.0F - t * t));
    }

    @Override
    public float getQuadSize(float partialTicks) {
        float t = ((float) this.age + partialTicks) / (float) this.lifetime;
        return this.quadSize * (1.0F - 0.35F * t);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880; // brilho maximo
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float size;
        private final int life;
        private final float gravity;
        private final float friction;

        public Provider(SpriteSet sprites, float size, int life, float gravity, float friction) {
            this.sprites = sprites;
            this.size = size;
            this.life = life;
            this.gravity = gravity;
            this.friction = friction;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new GlowParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites, size, life, gravity, friction);
        }
    }
}
