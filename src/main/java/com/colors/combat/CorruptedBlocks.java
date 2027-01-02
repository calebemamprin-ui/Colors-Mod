package com.colors.combat;

import com.colors.ColorsMod;
import com.colors.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Destruicao do Byn: os blocos atingidos primeiro ficam CORROMPIDOS (pretos/azuis, soltando pixels)
 * por alguns segundos e so depois se desfazem em pixels. Mesma regra de resistencia/nivel da destruicao normal.
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class CorruptedBlocks {
    private static final int MAX = 2500;
    private static final List<Entry> ENTRIES = new ArrayList<>();

    private static class Entry {
        final ServerLevel level;
        final BlockPos pos;
        final BlockState placed;
        final long end;

        Entry(ServerLevel level, BlockPos pos, BlockState placed, long end) {
            this.level = level;
            this.pos = pos;
            this.placed = placed;
            this.end = end;
        }
    }

    public static int corruptSphere(ServerLevel level, ServerPlayer player, Vec3 center, double radius, double power) {
        int count = 0;
        int r = (int) Math.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        long now = level.getGameTime();
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                double ny = y < 0 ? y * 1.6 : y;
                for (int z = -r; z <= r; z++) {
                    double dist = Math.sqrt(x * x + ny * ny + z * z);
                    if (dist > radius || ENTRIES.size() >= MAX) {
                        continue;
                    }
                    BlockPos pos = origin.offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    float resistance = DestructionHelper.resistance(level, pos, state);
                    if (resistance < 0) {
                        continue;
                    }
                    double reach = radius;
                    if (resistance > power) {
                        if (resistance > power * 8.0) {
                            continue;
                        }
                        reach = radius * 0.7 * Math.pow(power / resistance, 0.7);
                    }
                    reach *= 0.8 + level.random.nextDouble() * 0.2;
                    if (dist > reach || !level.mayInteract(player, pos)) {
                        continue;
                    }
                    double roll = level.random.nextDouble();
                    BlockState placed = roll < 0.6 ? Blocks.BLACK_CONCRETE.defaultBlockState()
                            : roll < 0.85 ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.BLUE_TERRACOTTA.defaultBlockState();
                    level.setBlock(pos, placed, Block.UPDATE_ALL);
                    ENTRIES.add(new Entry(level, pos, placed, now + 40 + (long) (dist * 3) + level.random.nextInt(30)));
                    count++;
                }
            }
        }
        if (count >= 5) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 0.5, center.z,
                    Math.min(60, 10 + count / 2), radius * 0.5, radius * 0.3, radius * 0.5, 0.02);
            level.sendParticles(ModParticles.CORRUPT_BIG.get(), center.x, center.y + 0.5, center.z,
                    Math.min(40, 5 + count / 4), radius * 0.5, radius * 0.4, radius * 0.5, 0.05);
        }
        return count;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel) || ENTRIES.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        long now = level.getGameTime();
        boolean sounded = false;
        Iterator<Entry> it = ENTRIES.iterator();
        int sampled = 0;
        while (it.hasNext()) {
            Entry en = it.next();
            if (en.level != level) {
                continue;
            }
            if (now >= en.end) {
                if (level.getBlockState(en.pos) == en.placed) {
                    level.setBlock(en.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    level.sendParticles(ModParticles.CORRUPT.get(), en.pos.getX() + 0.5, en.pos.getY() + 0.5, en.pos.getZ() + 0.5,
                            3, 0.3, 0.3, 0.3, 0.05);
                    if (!sounded) {
                        sounded = true;
                        level.playSound(null, en.pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
                    }
                }
                it.remove();
            } else if (sampled < 8 && level.random.nextInt(40) == 0) {
                sampled++; // alguns blocos corrompidos soltam pixels enquanto esperam
                level.sendParticles(ModParticles.CORRUPT.get(), en.pos.getX() + 0.5, en.pos.getY() + 1.0, en.pos.getZ() + 0.5,
                        2, 0.3, 0.2, 0.3, 0.02);
            }
        }
    }

    /** Ao fechar o mundo, os blocos ainda corrompidos se desfazem (nao ficam blocos pretos para sempre). */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Entry en : ENTRIES) {
            if (en.level.getBlockState(en.pos) == en.placed) {
                en.level.setBlock(en.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        ENTRIES.clear();
    }
}
