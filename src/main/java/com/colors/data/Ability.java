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
            "Raio flamejante. Com o nivel, alcanca mais longe, explode maior e destroi blocos."),
    FLAME_BURST(PlayerClass.RED, "Labareda", "flame_burst", 1, 20, 60,
            "Jato de fogo em cone. Com o nivel, fica maior e queima blocos fracos."),
    FLAME_IMBUE(PlayerClass.RED, "Imbuir Chamas", "flame_imbue", 2, 25, 600,
            "Imbui a espada e o escudo com fogo por um tempo."),
    HEAL(PlayerClass.RED, "Chama Curativa", "flame_heal", 3, 30, 200,
            "Cura voce e os aliados proximos."),
    FLAME_DASH(PlayerClass.RED, "Investida Flamejante", "flame_dash", 5, 25, 100,
            "Avanca em chamas, queimando e quebrando blocos fracos."),
    IGNEOUS_BLAST(PlayerClass.RED, "Explos\u00e3o \u00cdgnea", "igneous_blast", 8, 60, 400,
            "Explosao que destroi blocos conforme seu nivel."),

    // ---- BLUE (agua e super velocidade) ----
    WATER_ORBS(PlayerClass.BLUE, "Esferas d'\u00c1gua", "water_orbs", 1, 15, 40,
            "Esferas de agua teleguiadas que perseguem os inimigos. Cresce com o nivel."),
    LIGHTNING_DASH(PlayerClass.BLUE, "Rel\u00e2mpago Veloz", "lightning_dash", 1, 20, 50,
            "Teleporta em alta velocidade deixando um rastro de raios."),
    WATER_BUBBLE(PlayerClass.BLUE, "Bolha Protetora", "water_bubble", 3, 30, 240,
            "Bolha que te protege, apaga o fogo e afasta inimigos."),
    OVERCHARGE(PlayerClass.BLUE, "Sobrecarga", "overcharge", 5, 35, 400,
            "Velocidade extrema e municao eletrica por um tempo."),
    TIDAL_WAVE(PlayerClass.BLUE, "Onda de Mar\u00e9", "tidal_wave", 8, 50, 300,
            "Onda gigante que arrasta inimigos e destroi blocos fracos."),
    THUNDER_IMPACT(PlayerClass.BLUE, "Impacto Trovejante", "thunder_impact", 12, 70, 600,
            "Salto gigante: ao cair, voce e lancado para onde olha e explode em raios."),

    // ---- GREEN (vento e absorcao) ----
    WIND_SLASH(PlayerClass.GREEN, "Corte de Vento", "wind_slash", 1, 12, 30,
            "Lamina de vento em linha: empurra inimigos e corta blocos fracos. Cresce com o nivel."),
    WIND_VORTEX(PlayerClass.GREEN, "V\u00f3rtice", "wind_vortex", 1, 20, 80,
            "Puxa os inimigos para o ponto mirado."),
    ABSORB(PlayerClass.GREEN, "Absor\u00e7\u00e3o", "absorb", 3, 30, 300,
            "Absorve parte do dano que recebe e o converte em vida e energia."),
    WIND_DASH(PlayerClass.GREEN, "Impulso do Vento", "wind_dash", 5, 25, 100,
            "Avanca num impulso de vento, afastando quem estiver no caminho."),
    HURRICANE(PlayerClass.GREEN, "Furac\u00e3o", "hurricane", 8, 60, 450,
            "Furacao em volta de voce: joga os inimigos para o alto e quebra blocos fracos."),

    // ---- JET HUMAN (cyborg: energia e maquinas) ----
    JET_LASER(PlayerClass.JET_HUMAN, "Laser Concentrado", "jet_laser", 1, 12, 25,
            "Laser que atravessa inimigos. Segure a tecla para um feixe continuo (gasta Pulse)."),
    JET_ORBS(PlayerClass.JET_HUMAN, "Esferas de Energia", "jet_orbs", 1, 18, 50,
            "Esferas de energia teleguiadas que perseguem os inimigos."),
    JET_KICK(PlayerClass.JET_HUMAN, "Chute Propulsor", "jet_kick", 3, 25, 100,
            "Dash com propulsores na direcao da mira: se acertar, o chute explode."),
    JET_BARRIER(PlayerClass.JET_HUMAN, "Barreira de Energia", "jet_barrier", 5, 30, 300,
            "Barreira que reduz bastante o dano e rebate projeteis em todas as direcoes."),
    JET_MISSILES(PlayerClass.JET_HUMAN, "M\u00edsseis Teleguiados", "jet_missiles", 8, 45, 250,
            "Salva de misseis que sobe e cai sobre os inimigos."),
    JET_CANNON(PlayerClass.JET_HUMAN, "Canh\u00e3o de Pulso", "jet_cannon", 12, 70, 600,
            "Carrega e lanca uma esfera gigante que arrasta quem tocar ate explodir."),

    // ---- BYN (corrupcao: pixels pretos; sem buffs nem defesa) ----
    BYN_BALL(PlayerClass.BYN, "Esfera Corrompida", "byn_ball", 1, 15, 40,
            "Lanca uma bola de pixels corrompidos: dano, atordoa e cega por ate 2s."),
    BYN_BEAM(PlayerClass.BYN, "Raio Corrompido", "byn_beam", 1, 12, 30,
            "Feixe de pixels instantaneo que corrompe o alvo por 1s."),
    BYN_GLITCH(PlayerClass.BYN, "Salto Corrompido", "byn_glitch", 3, 20, 80,
            "Teleporta na direcao da mira deixando um rastro de pixels que corrompe quem estiver no caminho."),
    BYN_RAIN(PlayerClass.BYN, "Chuva de Pixels", "byn_rain", 5, 35, 200,
            "Uma chuva de pixels corrompidos cai na area mirada."),
    BYN_VORTEX(PlayerClass.BYN, "V\u00f3rtice Corrompido", "byn_vortex", 8, 50, 300,
            "Suga os inimigos para um vortice que colapsa e os corrompe."),
    BYN_COLLAPSE(PlayerClass.BYN, "Colapso Corrompido", "byn_collapse", 12, 70, 600,
            "Onda de corrupcao em volta de voce: dano, atordoamento e terreno corrompido."),

    // ---- RIN (localizar qualquer coisa) ----
    RIN_LOCATE(PlayerClass.RIN, "Localizar", "rin_locate", 1, 20, 100,
            "Escolha uma estrutura, bioma ou jogador: Rin marca onde fica (seta e coordenadas)."),
    RIN_WEAK(PlayerClass.RIN, "Ponto Fraco", "rin_weak", 1, 30, 200,
            "Marca todos ao redor (so voce ve): seus golpes causam 2x de dano neles."),
    RIN_GROUND(PlayerClass.RIN, "Ponto Fraco do Ch\u00e3o", "rin_ground", 3, 40, 300,
            "Marca o chao em volta do ponto mirado: ao bater nele, o chao inteiro explode."),
    RIN_ZERO(PlayerClass.RIN, "Olhar do Zero", "rin_zero", 5, 50, 400,
            "Marca quem pode sofrer um Zero Breaker: a chance contra eles aumenta muito.");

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
