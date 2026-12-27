package com.colors.item;

import com.colors.ClassManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

/**
 * Espada completamente vermelha: indestrutivel e SEM poderes proprios.
 * So incendeia quem for atingido enquanto o Red estiver com as armas imbuidas (habilidade Imbuir Chamas).
 */
public class RedSwordItem extends SwordItem {
    public RedSwordItem(Properties properties) {
        // dano total = 1 (base) + 4 (material) + 3 = 8 | velocidade de ataque 1.6
        super(RedTier.INSTANCE, 3, -2.4F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && ClassManager.isImbued(player)) {
            target.setSecondsOnFire(5);
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
