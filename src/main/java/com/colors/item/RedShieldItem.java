package com.colors.item;

import net.minecraft.world.item.ShieldItem;

/**
 * Escudo magico vermelho. Funciona como um escudo normal (segure o botao direito),
 * nao quebra, cria uma barreira de particulas e queima quem bater nele (veja ItemEvents).
 */
public class RedShieldItem extends ShieldItem {
    public RedShieldItem(Properties properties) {
        super(properties);
    }
}
