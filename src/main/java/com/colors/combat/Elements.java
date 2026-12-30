package com.colors.combat;

import com.colors.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Efeitos de elemento no mundo: fogo cozinha itens no chao; agua vira lava em pedra e apaga fogo. */
public class Elements {

    /** Itens crus no chao dentro da area sao cozidos (ferro bruto vira barra, tronco vira carvao, carne crua vira cozida...). */
    public static void cook(ServerLevel level, AABB box) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            cookOne(level, item);
        }
    }

    public static void cookCone(ServerLevel level, Vec3 eye, Vec3 look, double reach, double minDot) {
        AABB box = new AABB(eye, eye.add(look.scale(reach))).inflate(reach * 0.6);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            Vec3 rel = item.position().subtract(eye);
            double dist = rel.length();
            if (dist > reach || dist < 0.01 || rel.normalize().dot(look) < minDot) {
                continue;
            }
            cookOne(level, item);
        }
    }

    private static void cookOne(ServerLevel level, ItemEntity item) {
        ItemStack stack = item.getItem();
        ItemStack one = stack.copy();
        one.setCount(1);
        Optional<SmeltingRecipe> recipe = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(one), level);
        if (recipe.isEmpty()) {
            return;
        }
        ItemStack out = recipe.get().getResultItem(level.registryAccess()).copy();
        out.setCount(Math.min(out.getMaxStackSize(), out.getCount() * stack.getCount()));
        item.setItem(out);
        level.sendParticles(ModParticles.FIRE_PUFF.get(), item.getX(), item.getY() + 0.3, item.getZ(), 4, 0.2, 0.2, 0.2, 0.03);
        level.sendParticles(ParticleTypes.SMOKE, item.getX(), item.getY() + 0.3, item.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
        level.playSound(null, item.getX(), item.getY(), item.getZ(), SoundEvents.CAMPFIRE_CRACKLE,
                SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** Agua: lava parada vira obsidiana, lava correndo vira pedregulho, e blocos de fogo se apagam. */
    public static void douse(ServerLevel level, ServerPlayer player, Vec3 center, double radius) {
        BlockPos origin = BlockPos.containing(center);
        int r = (int) Math.ceil(radius);
        int count = 0;
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + y * y + z * z > radius * radius) {
                        continue;
                    }
                    BlockPos p = origin.offset(x, y, z);
                    BlockState st = level.getBlockState(p);
                    if (st.isAir()) {
                        continue;
                    }
                    if (st.getFluidState().is(FluidTags.LAVA) && level.mayInteract(player, p)) {
                        level.setBlock(p, (st.getFluidState().isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE)
                                .defaultBlockState(), Block.UPDATE_ALL);
                        count++;
                    } else if (st.is(BlockTags.FIRE) && level.mayInteract(player, p)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        count++;
                    }
                }
            }
        }
        if (count > 0) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + 0.5, center.z,
                    Math.min(30, 5 + count), radius * 0.4, 0.4, radius * 0.4, 0.02);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }

    /** Levanta blocos da superficie (so os fracos para o poder informado): eles sobem e caem de volta com a gravidade. */
    public static int lift(ServerLevel level, ServerPlayer player, Vec3 center, double radius, int max, double power, double up) {
        int n = 0;
        for (int tries = 0; tries < max * 6 && n < max; tries++) {
            double a = level.random.nextDouble() * 2 * Math.PI;
            double r = level.random.nextDouble() * radius;
            BlockPos column = BlockPos.containing(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos pos = column.offset(0, dy, 0);
                BlockState st = level.getBlockState(pos);
                if (st.isAir() || !level.getBlockState(pos.above()).isAir()) {
                    continue;
                }
                float res = DestructionHelper.resistance(level, pos, st);
                if (res >= 0 && res <= power && st.isCollisionShapeFullBlock(level, pos) && level.mayInteract(player, pos)) {
                    FallingBlockEntity fb = FallingBlockEntity.fall(level, pos, st);
                    fb.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.4, up * (0.6 + level.random.nextDouble() * 0.6),
                            (level.random.nextDouble() - 0.5) * 0.4);
                    fb.hurtMarked = true;
                    n++;
                }
                break;
            }
        }
        return n;
    }
}
