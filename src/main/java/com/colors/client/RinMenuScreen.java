package com.colors.client;

import com.colors.network.ModNetwork;
import com.colors.network.RinLocatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Menu do Rin: escolher uma estrutura, um bioma ou um jogador para localizar. */
public class RinMenuScreen extends Screen {
    private static final String[][] STRUCTURES = {
            {"Vila (plan\u00edcie)", "village_plains"}, {"Vila (deserto)", "village_desert"},
            {"Vila (savana)", "village_savanna"}, {"Vila (neve)", "village_snowy"}, {"Vila (taiga)", "village_taiga"},
            {"Fortaleza (Stronghold)", "stronghold"}, {"Mans\u00e3o", "mansion"}, {"Monumento oce\u00e2nico", "monument"},
            {"Templo do deserto", "desert_pyramid"}, {"Templo da selva", "jungle_pyramid"}, {"Iglu", "igloo"},
            {"Posto de saqueadores", "pillager_outpost"}, {"Cidade Antiga", "ancient_city"},
            {"Fortaleza do Nether", "fortress"}, {"Bast\u00e3o", "bastion_remnant"}, {"Cidade do End", "end_city"},
            {"Cabana de bruxa", "swamp_hut"}, {"Tesouro enterrado", "buried_treasure"}, {"Mina", "mineshaft"},
            {"Naufr\u00e1gio", "shipwreck"}, {"Ru\u00ednas de trilha", "trail_ruins"},
    };
    private static final String[][] BIOMES = {
            {"Plan\u00edcie", "plains"}, {"Floresta", "forest"}, {"Deserto", "desert"}, {"Selva", "jungle"},
            {"Taiga", "taiga"}, {"P\u00e2ntano", "swamp"}, {"Savana", "savanna"}, {"Mesa (Badlands)", "badlands"},
            {"Plan\u00edcie nevada", "snowy_plains"}, {"Oceano", "ocean"}, {"Oceano profundo", "deep_ocean"},
            {"Cogumelos", "mushroom_fields"}, {"Cerejeiras", "cherry_grove"}, {"Floresta escura", "dark_forest"},
            {"Bosque de vidoeiros", "birch_forest"}, {"Picos de gelo", "ice_spikes"}, {"Mangue", "mangrove_swamp"},
            {"Prado", "meadow"}, {"Picos congelados", "frozen_peaks"}, {"Picos irregulares", "jagged_peaks"},
            {"Praia", "beach"}, {"Rio", "river"}, {"Floresta de flores", "flower_forest"},
            {"Cavernas exuberantes", "lush_caves"}, {"Cavernas de estalactites", "dripstone_caves"},
            {"Deep Dark", "deep_dark"}, {"Nether (ermos)", "nether_wastes"}, {"Vale das almas", "soul_sand_valley"},
            {"Floresta carmesim", "crimson_forest"}, {"Floresta distorcida", "warped_forest"},
            {"Deltas de basalto", "basalt_deltas"},
    };
    private int tab = 0;
    private int page = 0;

    public RinMenuScreen() {
        super(Component.literal("Rin - Localizar"));
    }

    private String[][] items() {
        if (tab == 0) {
            return STRUCTURES;
        }
        if (tab == 1) {
            return BIOMES;
        }
        List<String[]> list = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                String name = info.getProfile().getName();
                if (mc.player != null && name.equals(mc.player.getGameProfile().getName())) {
                    continue;
                }
                list.add(new String[]{name, name});
            }
        }
        return list.toArray(new String[0][]);
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        String[] tabs = {"Estrutura", "Bioma", "Jogador"};
        for (int i = 0; i < 3; i++) {
            final int t = i;
            this.addRenderableWidget(Button.builder(Component.literal((tab == i ? "> " : "") + tabs[i]), b -> {
                tab = t;
                page = 0;
                this.rebuildWidgets();
            }).bounds(cx - 150 + i * 100, 28, 96, 20).build());
        }
        String[][] items = items();
        int perPage = 12;
        int pages = Math.max(1, (items.length + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int n = 0; n < perPage; n++) {
            int idx = page * perPage + n;
            if (idx >= items.length) {
                break;
            }
            String[] item = items[idx];
            this.addRenderableWidget(Button.builder(Component.literal(item[0]), b -> choose(item))
                    .bounds(cx - 145 + (n % 2) * 150, 56 + (n / 2) * 23, 140, 20).build());
        }
        this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            page = Math.max(0, page - 1);
            this.rebuildWidgets();
        }).bounds(cx - 60, this.height - 30, 40, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            page++;
            this.rebuildWidgets();
        }).bounds(cx + 20, this.height - 30, 40, 20).build());
    }

    private void choose(String[] item) {
        ModNetwork.CHANNEL.sendToServer(new RinLocatePacket(tab, item[1], item[0]));
        this.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFD020);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
