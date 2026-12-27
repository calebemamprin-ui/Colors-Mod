package com.colors.item;

import com.colors.ClassManager;
import com.colors.combat.GunHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Pistola azul do Blue: botao direito atira. Nao quebra e nao precisa de municao. */
public class BlueGunItem extends Item {
    public BlueGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            GunHandler.fire(serverPlayer);
            // Em Sobrecarga a pistola atira mais rapido
            player.getCooldowns().addCooldown(this, ClassManager.isOvercharged(serverPlayer) ? 4 : 8);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
