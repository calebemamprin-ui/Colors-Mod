package com.colors.data;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Todas as habilidades do mod. A ORDEM define o slot na barra:
 * a primeira habilidade de cada origem e o slot 1, a segunda e o slot 2...
 * unlockLevel = nivel necessario | cost = gasto de Chroma/Pulse | cooldown em ticks (20 = 1 segundo)
 * iconName = arquivo em assets/colors/textures/gui/abilities/<iconName>.png (32x32)
 */
public enum Ability {
    // ---- RED (fogo e cura) ----
    FIRE_BOLT(PlayerClass.RED, "Raio de Fogo", "fire_bolt", 1, 10, 20,
            "Raio flamejante. Com o nivel, alcan\u00e7a mais longe, explode maior e destroi blocos."),
    FLAME_BURST(PlayerClass.RED, "Labareda", "flame_burst", 1, 20, 60,
            "Jato de fogo em cone. Com o nivel, fica maior e queima blocos fracos."),
    HEAL(PlayerClass.RED, "Chama Curativa", "flame_heal", 3, 30, 200,
            "Cura voce e os aliados proximos."),
    FLAME_DASH(PlayerClass.RED, "Investida Flamejante", "flame_dash", 5, 25, 100,
            "Avanca em chamas, queimando e quebrando blocos fracos."),
    IGNEOUS_BLAST(PlayerClass.RED, "Explos\u00e3o \u00cdgnea", "igneous_blast", 8, 60, 400,
            "Explosao que destroi blocos conforme seu nivel.");

    public final PlayerClass owner;
    public final String displayName;
    public final ResourceLocation icon;
    public final int unlockLevel;
    public final int cost;
    public final int cooldown;
    public final String description;

    Ability(PlayerClass owner, String displayName, String iconName, int unlockLevel, int cost, int cooldown,
            String description) {
        this.owner = owner;
        this.displayName = displayName;
        this.icon = new ResourceLocation("colors", "textures/gui/abilities/" + iconName + ".png");
        this.unlockLevel = unlockLevel;
        this.cost = cost;
        this.cooldown = cooldown;
        this.description = description;
    }

    private static final Map<PlayerClass, List<Ability>> BY_CLASS = new EnumMap<>(PlayerClass.class);

    static {
        for (Ability ability : values()) {
            BY_CLASS.computeIfAbsent(ability.owner, k -> new ArrayList<>()).add(ability);
        }
    }

    public static List<Ability> forClass(PlayerClass playerClass) {
        List<Ability> list = BY_CLASS.get(playerClass);
        return list == null ? List.of() : list;
    }
}
