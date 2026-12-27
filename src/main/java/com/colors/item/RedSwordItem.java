package com.colors.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

/** Espada completamente vermelha: indestrutivel e incendeia quem for atingido. */
public class RedSwordItem extends SwordItem {
    public RedSwordItem(Properties properties) {
        // dano total = 1 (base) + 4 (material) + 3 = 8 | velocidade de ataque 1.6
        super(RedTier.INSTANCE, 3, -2.4F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.setSecondsOnFire(4);
        return super.hurtEnemy(stack, target, attacker);
    }
}
