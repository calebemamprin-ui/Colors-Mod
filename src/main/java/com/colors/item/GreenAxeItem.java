package com.colors.item;

import net.minecraft.world.item.AxeItem;

/** Machado de guerra do Green: pesado (dano total 10, ataque lento), indestrutivel e sem poderes proprios. */
public class GreenAxeItem extends AxeItem {
    public GreenAxeItem(Properties properties) {
        super(GreenTier.INSTANCE, 5.0F, -3.0F, properties);
    }
}
