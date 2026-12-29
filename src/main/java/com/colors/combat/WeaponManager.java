package com.colors.combat;

import com.colors.ClassManager;
import com.colors.EnergyManager;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import com.colors.item.BlueGunItem;
import com.colors.item.GreenAxeItem;
import com.colors.item.ModItems;
import com.colors.item.RedShieldItem;
import com.colors.item.RedSwordItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Invocar e guardar as armas da origem (tecla Z). As armas nao nascem com o jogador e somem ao morrer. */
public class WeaponManager {
    private static final int SUMMON_COST = 15;   // Chroma/Pulse gasto ao invocar
    private static final int REFUND = 10;        // devolvido ao guardar
    private static final int BROKEN_LOCK = 400;  // 20s sem poder invocar depois de o escudo quebrar

    public static boolean isSummonedWeapon(ItemStack stack) {
        Item i = stack.getItem();
        return i instanceof RedSwordItem || i instanceof RedShieldItem || i instanceof BlueGunItem
                || i instanceof GreenAxeItem;
    }

    public static void toggle(ServerPlayer player) {
        PlayerClassData d = ClassManager.getData(player);
        if (d == null || d.getPlayerClass() == PlayerClass.NONE) {
            return;
        }
        PlayerClass pc = d.getPlayerClass();
        Inventory inv = player.getInventory();
        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position().add(0, 1.0, 0);

        // Ja tem armas: guarda todas e recebe um pouco de energia de volta
        boolean had = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isSummonedWeapon(inv.getItem(i))) {
                inv.setItem(i, ItemStack.EMPTY);
                had = true;
            }
        }
        if (had) {
            if (pc.hasEnergy()) {
                d.setEnergy(Math.min(EnergyManager.maxEnergy(d), d.getEnergy() + REFUND));
                ClassManager.sync(player);
            }
            effect(level, pos, pc, false);
            return;
        }

        if (pc != PlayerClass.RED && pc != PlayerClass.BLUE && pc != PlayerClass.GREEN) {
            player.displayClientMessage(Component.literal("Sua origem ainda n\u00e3o tem armas."), true);
            return;
        }
        long now = level.getGameTime();
        if (now < d.getWeaponLockEnd()) {
            player.displayClientMessage(Component.literal("Arma quebrada! Aguarde " + (int) Math.ceil((d.getWeaponLockEnd() - now) / 20.0) + "s"), true);
            return;
        }
        if (d.getEnergy() < SUMMON_COST) {
            player.displayClientMessage(Component.literal(pc.energyName() + " insuficiente!"), true);
            return;
        }

        if (pc == PlayerClass.RED) {
            place(player, new ItemStack(ModItems.RED_SWORD.get()), false);
            place(player, new ItemStack(ModItems.RED_SHIELD.get()), true);
        } else if (pc == PlayerClass.BLUE) {
            place(player, new ItemStack(ModItems.BLUE_GUN.get()), false);
        } else {
            place(player, new ItemStack(ModItems.GREEN_AXE.get()), false);
        }
        d.setEnergy(d.getEnergy() - SUMMON_COST);
        ClassManager.sync(player);
        effect(level, pos, pc, true);
    }

    /** Arma na mao principal (se o slot atual estiver livre) ou em outro slot; escudo vai para a mao esquerda. */
    private static void place(ServerPlayer player, ItemStack stack, boolean offhand) {
        Inventory inv = player.getInventory();
        if (offhand && player.getOffhandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.OFF_HAND, stack);
        } else if (!offhand && inv.getItem(inv.selected).isEmpty()) {
            inv.setItem(inv.selected, stack);
        } else if (!inv.add(stack)) {
            player.displayClientMessage(Component.literal("Invent\u00e1rio cheio!"), true);
        }
    }

    /** O escudo quebrou (ataque forte): some e as armas ficam bloqueadas por um tempo. */
    public static void breakShield(ServerPlayer player, PlayerClassData d) {
        ServerLevel level = player.serverLevel();
        d.setWeaponLockEnd(level.getGameTime() + BROKEN_LOCK);
        d.setShieldHits(0);
        Vec3 p = player.getEyePosition().add(player.getLookAngle().scale(1.0));
        level.sendParticles(Effects.RED_DUST, p.x, p.y - 0.3, p.z, 50, 0.5, 0.6, 0.5, 0.1);
        level.sendParticles(ParticleTypes.CRIT, p.x, p.y - 0.3, p.z, 20, 0.5, 0.6, 0.5, 0.3);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BREAK,
                SoundSource.PLAYERS, 1.0F, 0.9F);
        player.displayClientMessage(Component.literal("O escudo quebrou!"), true);
        player.getServer().execute(() -> {
            Inventory inv = player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i).getItem() instanceof RedShieldItem) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            player.stopUsingItem();
        });
    }

    private static void effect(ServerLevel level, Vec3 pos, PlayerClass pc, boolean summon) {
        Effects.ring(level, pos.add(0, -0.9, 0), summon ? 1.3 : 1.0, 20, Effects.classDust(pc));
        Effects.spiral(level, pos.add(0, -1.0, 0), 0.7, 2.0, 1.5, 20, Effects.classDust(pc), 0.0);
        Effects.burst(level, pos, ParticleTypes.CRIT, 15, 0.5, 0.2);
        level.playSound(null, pos.x, pos.y, pos.z, summon ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 0.6F, summon ? 1.6F : 1.2F);
    }
}
