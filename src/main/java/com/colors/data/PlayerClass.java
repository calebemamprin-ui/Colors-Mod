package com.colors.data;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Todas as origens possiveis do jogador.
 * Os bonus ficam aqui: e so mudar os numeros para balancear.
 * vida = pontos de vida extra (2 pontos = 1 coracao)
 * armadura/resistencia = armor, toughness e knockback resistance
 * dano = dano de ataque extra
 * velocidade = fracao extra (0.10 = +10%)
 */
public enum PlayerClass {
    NONE(Category.NONE, "Nenhuma", ChatFormatting.WHITE, 0, 0, 0, 0, 0, 0),
    HUMAN(Category.HUMAN, "Humano", ChatFormatting.WHITE, 0, 0, 0, 0, 0, 0),

    //                      categoria           nome        cor                  vida armadura toughness knockback dano velocidade
    RED(Category.COLOR, "Red", ChatFormatting.RED, 10, 10, 4, 0.5, 4, 0.10),
    BLUE(Category.COLOR, "Blue", ChatFormatting.BLUE, 6, 5, 2, 0.1, 3, 0.30),
    GREEN(Category.COLOR, "Green", ChatFormatting.GREEN, 20, 5, 2, 0.2, 3, 0.25),

    JET_HUMAN(Category.META_HUMAN, "Jet Human", ChatFormatting.AQUA, 10, 8, 3, 0.3, 5, 0.12),
    BYN(Category.META_HUMAN, "Byn", ChatFormatting.DARK_GRAY, 6, 2, 0, 0.0, 6, 0.30),
    RIN(Category.META_HUMAN, "Rin", ChatFormatting.YELLOW, 8, 4, 1, 0.1, 3, 0.20);

    public enum Category { NONE, HUMAN, COLOR, META_HUMAN }

    public final Category category;
    public final String displayName;
    public final ChatFormatting color;
    public final double health;
    public final double armor;
    public final double toughness;
    public final double knockbackResistance;
    public final double damage;
    public final double speed;

    PlayerClass(Category category, String displayName, ChatFormatting color, double health, double armor,
                double toughness, double knockbackResistance, double damage, double speed) {
        this.category = category;
        this.displayName = displayName;
        this.color = color;
        this.health = health;
        this.armor = armor;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.damage = damage;
        this.speed = speed;
    }

    public static PlayerClass fromId(int id) {
        PlayerClass[] all = values();
        return (id >= 0 && id < all.length) ? all[id] : NONE;
    }

    public boolean hasEnergy() {
        return category == Category.COLOR || category == Category.META_HUMAN;
    }

    /** Chroma para os Colors, Pulse para os Meta Humans. */
    public String energyName() {
        return category == Category.COLOR ? "Chroma" : (category == Category.META_HUMAN ? "Pulse" : "");
    }

    public Component coloredName() {
        return Component.literal(displayName).withStyle(color);
    }

    public Component statsDescription() {
        if (category == Category.NONE || category == Category.HUMAN) {
            return Component.literal("Sem b\u00f4nus. Pode evoluir no RPG e virar um Color.");
        }
        return Component.literal(
                "Vida: +" + Math.round(health / 2) + " cora\u00e7\u00f5es\n"
                        + "Armadura: +" + Math.round(armor) + "\n"
                        + "Dano: +" + Math.round(damage) + "\n"
                        + "Velocidade: +" + Math.round(speed * 100) + "%\n"
                        + "Resist\u00eancia a empurr\u00e3o: +" + Math.round(knockbackResistance * 100) + "%"
                        + (this == RED ? "\nImunidade a fogo e lava" : ""));
    }
}
