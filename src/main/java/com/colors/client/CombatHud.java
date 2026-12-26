package com.colors.client;

import com.colors.ColorsMod;
import com.colors.data.PlayerClass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Troca a hotbar normal pela barra de habilidades quando o modo combate esta ligado. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID, value = Dist.CLIENT)
public class CombatHud {
    private static final int SLOTS = 9;
    private static final int SIZE = 20;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!ClientClassData.combatMode || event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }
        event.setCanceled(true); // esconde a hotbar normal

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        GuiGraphics g = event.getGuiGraphics();
        PlayerClass pc = ClientClassData.current;
        Integer colorValue = pc.color.getColor();
        int accent = 0xFF000000 | (colorValue != null ? colorValue : 0xFFFFFF);

        int x0 = g.guiWidth() / 2 - (SLOTS * SIZE) / 2;
        int y = g.guiHeight() - 22;

        g.fill(x0 - 2, y - 2, x0 + SLOTS * SIZE + 2, y + SIZE + 2, 0xAA000000);

        for (int i = 0; i < SLOTS; i++) {
            int sx = x0 + i * SIZE;
            boolean selected = (i == ClientClassData.selectedSlot);
            g.fill(sx + 1, y + 1, sx + SIZE - 1, y + SIZE - 1, 0xFF2B2B2B);
            if (selected) {
                outline(g, sx, y, SIZE, SIZE, accent);
            }
            // Ainda nao ha habilidades: mostra so o numero do slot
            g.drawCenteredString(mc.font, String.valueOf(i + 1), sx + SIZE / 2, y + 6,
                    selected ? 0xFFFFFF : 0x777777);
        }

        g.drawString(mc.font, "COMBATE", x0 + SLOTS * SIZE + 8, y + 6, accent, true);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
