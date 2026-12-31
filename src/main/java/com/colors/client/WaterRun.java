package com.colors.client;

import com.colors.data.PlayerClass;
import com.colors.particle.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * Correr sobre a agua: do nivel 25 em diante, correndo (sprint) o jogador fica na superficie da agua,
 * deixando respingos e ondas. Agachar ou parar de correr faz afundar normalmente.
 * (Em servidor multiplayer, pode ser preciso ligar allow-flight=true no server.properties.)
 */
public class WaterRun {
    /** Velocidade de movimento (ja contando o sprint) necessaria. Blue chega bem antes do Red. */
    public static final double MIN_SPEED = 0.19;

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || ClientClassData.current == PlayerClass.NONE
                || p.getAttributeValue(Attributes.MOVEMENT_SPEED) < MIN_SPEED || !p.isSprinting() || p.isShiftKeyDown()
                || p.isSpectator() || p.getAbilities().flying) {
            return;
        }
        ClientLevel level = mc.level;
        BlockPos bp = BlockPos.containing(p.getX(), p.getY() - 0.1, p.getZ());
        FluidState fs = level.getFluidState(bp);
        if (!fs.is(FluidTags.WATER) || !level.getFluidState(bp.above()).isEmpty()) {
            return;
        }
        double surface = bp.getY() + fs.getHeight(level, bp);
        Vec3 m = p.getDeltaMovement();
        if (p.getY() > surface + 0.15 || p.getY() < surface - 0.9 || m.y > 0.2) {
            return;
        }
        if (p.getY() < surface) {
            p.setPos(p.getX(), surface, p.getZ());
        }
        p.setDeltaMovement(m.x, 0.0, m.z);
        p.setOnGround(true);
        p.fallDistance = 0;

        // efeito: respingos atras dos pes e uma ondinha de agua
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.SPLASH, p.getX() + (level.random.nextDouble() - 0.5) * 0.6, surface + 0.05,
                    p.getZ() + (level.random.nextDouble() - 0.5) * 0.6, -m.x * 0.5, 0.18, -m.z * 0.5);
        }
        level.addParticle(ModParticles.WATER_PUFF.get(), p.getX(), surface + 0.1, p.getZ(), -m.x * 0.3, 0.05, -m.z * 0.3);
        if (p.tickCount % 5 == 0) {
            level.playLocalSound(p.getX(), surface, p.getZ(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.3F, 1.7F, false);
        }
    }
}
