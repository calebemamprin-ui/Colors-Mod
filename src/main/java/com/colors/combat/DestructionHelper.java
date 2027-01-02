package com.colors.combat;

import com.colors.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Destruicao de blocos pelas habilidades.
 * Cada bloco tem uma "resistencia"; se o poder de destruicao (que cresce com o nivel) for maior ou igual,
 * o bloco quebra em toda a area. Se for MENOR, ele ainda quebra, mas so perto do centro (area bem menor,
 * proporcional a quanto falta de nivel). Blocos muito duros (acima de 8x o seu poder), bedrock, baus e liquidos nao quebram.
 * A cratera e irregular e mais rasa para baixo (para nao abrir buracos fundos no chao).
 * Os blocos somem em silencio (para nao pesar) e tocam alguns sons de quebra por tick, do tipo de cada bloco
 * (terra, pedra, vidro...).
 */
public class DestructionHelper {
    /** Maximo de "explosoes de detritos" mostradas por ataque. */
    public static final int DEBRIS_BUDGET = 30;
    private static final int MAX_SOUNDS_PER_TICK = 8;

    private static long soundTick = -1;
    private static int soundCount = 0;

    /** Retorna a resistencia do bloco, ou -1 se ele nunca pode ser destruido. */
    public static float resistance(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return -1;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || state.hasBlockEntity()) {
            return -1;
        }
        float factor = 1.0F;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            factor = 1.5F;
        } else if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            factor = 0.6F;
        } else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(BlockTags.MINEABLE_WITH_HOE)
                || state.is(BlockTags.LEAVES)) {
            factor = 0.8F;
        }
        return Math.max(hardness, 0.1F) * factor;
    }

    public static boolean tryDestroy(ServerLevel level, BlockPos pos, ServerPlayer player, double power) {
        return tryDestroy(level, pos, player, power, null);
    }

    /** Quebra o bloco so se o poder for suficiente (usado por habilidades em linha/cone). */
    public static boolean tryDestroy(ServerLevel level, BlockPos pos, ServerPlayer player, double power,
                                     int[] debrisBudget) {
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        float resistance = resistance(level, pos, state);
        if (resistance < 0) {
            return false;
        }
        if (resistance > power) {
            // Falta nivel: ainda ha uma chance (menor quanto mais duro o bloco); muito duro nao quebra
            if (resistance > power * 8.0 || level.random.nextDouble() > 0.45 * Math.pow(power / resistance, 0.8)) {
                return false;
            }
        }
        removeBlock(level, pos, state, debrisBudget);
        return true;
    }

    private static void removeBlock(ServerLevel level, BlockPos pos, BlockState state, int[] debrisBudget) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (debrisBudget != null && debrisBudget[0] > 0 && level.random.nextInt(5) == 0) {
            debrisBudget[0]--;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.1);
        }
        // Som de quebra do tipo do bloco (terra, pedra, vidro...), limitado por tick
        long now = level.getGameTime();
        if (now != soundTick) {
            soundTick = now;
            soundCount = 0;
        }
        if (soundCount < MAX_SOUNDS_PER_TICK && level.random.nextInt(3) == 0) {
            soundCount++;
            level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS,
                    1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        }
    }

    /**
     * Destroi blocos numa area redonda. Blocos "fracos" para o seu nivel quebram em toda a area;
     * blocos mais duros que o seu poder quebram so perto do centro.
     */
    public static int destroySphere(ServerLevel level, ServerPlayer player, Vec3 center, double radius, double power) {
        int count = 0;
        int[] debris = {DEBRIS_BUDGET};
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                double ny = y < 0 ? y * 1.6 : y;   // para baixo a cratera e mais rasa
                for (int z = -r; z <= r; z++) {
                    double dist = Math.sqrt(x * x + ny * ny + z * z);
                    if (dist > radius) {
                        continue;
                    }
                    BlockPos pos = origin.offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    float resistance = resistance(level, pos, state);
                    if (resistance < 0) {
                        continue;
                    }
                    double reach = radius;
                    if (resistance > power) {
                        if (resistance > power * 8.0) {
                            continue;
                        }
                        // Falta nivel: ainda quebra, mas so perto do centro (quanto mais falta, menor a area)
                        reach = radius * 0.7 * Math.pow(power / resistance, 0.7);
                    }
                    reach *= 0.8 + level.random.nextDouble() * 0.2; // borda irregular
                    if (dist > reach || !level.mayInteract(player, pos)) {
                        continue;
                    }
                    removeBlock(level, pos, state, debris);
                    count++;
                }
            }
        }
        if (count >= 5) { // destruicao media: nuvem de fumaca e poeira; grande: fumaca que sobe
            int n = Math.min(150, 30 + count);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 0.3, center.z, n,
                    radius * 0.5, radius * 0.4, radius * 0.5, 0.03);
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.3, center.z, n / 4,
                    radius * 0.6, radius * 0.4, radius * 0.6, 0.05);
            if (count >= 20) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 0.5, center.z, 16,
                        radius * 0.5, 0.3, radius * 0.5, 0.02);
            }
        }
        return count;
    }
}
