package com.colors.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Destruicao de blocos pelas habilidades.
 * Cada bloco tem uma "resistencia"; o ataque so destroi se o poder de destruicao
 * do jogador (que cresce com o nivel) for maior ou igual a ela.
 *
 * Exemplos (nivel minimo para destruir): grama/terra/areia/folhas/vidro = 1,
 * madeira = 2, pedra = 6, pedregulho = 9, minerios profundos = 15, bloco de ferro = 27.
 * Obsidiana, bedrock, baus e liquidos nunca sao destruidos.
 *
 * OTIMIZACAO: os blocos sao removidos em silencio (sem o efeito/som de quebra de cada bloco, que
 * gerava milhares de particulas no cliente e derrubava o FPS). No lugar, so alguns blocos
 * soltam detritos, o suficiente para dar a sensacao de destruicao.
 */
public class DestructionHelper {
    /** Maximo de "explosoes de detritos" mostradas por ataque. */
    public static final int DEBRIS_BUDGET = 30;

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
            factor = 1.5F;      // pedra e metais: mais dificeis
        } else if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            factor = 0.6F;      // madeira: facil
        } else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(BlockTags.MINEABLE_WITH_HOE)
                || state.is(BlockTags.LEAVES)) {
            factor = 0.8F;      // terra, grama, areia, folhas: muito facil
        }
        return Math.max(hardness, 0.1F) * factor;
    }

    public static boolean tryDestroy(ServerLevel level, BlockPos pos, ServerPlayer player, double power) {
        return tryDestroy(level, pos, player, power, null);
    }

    /** debrisBudget: contador de detritos restantes (compartilhado pelo ataque inteiro); pode ser null. */
    public static boolean tryDestroy(ServerLevel level, BlockPos pos, ServerPlayer player, double power,
                                     int[] debrisBudget) {
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        float resistance = resistance(level, pos, state);
        if (resistance < 0 || resistance > power) {
            return false;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (debrisBudget != null && debrisBudget[0] > 0 && level.random.nextInt(5) == 0) {
            debrisBudget[0]--;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.1);
        }
        return true;
    }

    /** Destroi os blocos fracos o bastante dentro de uma esfera. Retorna quantos foram destruidos. */
    public static int destroySphere(ServerLevel level, ServerPlayer player, Vec3 center, double radius, double power) {
        int count = 0;
        int[] debris = {DEBRIS_BUDGET};
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        double radiusSq = radius * radius;
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + y * y + z * z > radiusSq) {
                        continue;
                    }
                    if (tryDestroy(level, origin.offset(x, y, z), player, power, debris)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
