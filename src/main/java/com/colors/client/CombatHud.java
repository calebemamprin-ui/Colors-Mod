package com.colors.client;

import com.colors.ColorsMod;
import com.colors.LevelManager;
import com.colors.data.Ability;
import com.colors.data.PlayerClass;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** No modo combate: troca a hotbar pela barra de habilidades e mostra energia, nivel e XP. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID, value = Dist.CLIENT)
public class CombatHud {
    private static final int SLOTS = 9;
    private static final int SIZE = 20;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!ClientClassData.combatMode) {
            return;
        }
        // A barra de XP do Minecraft sai para dar lugar a barra de energia
        if (event.getOverlay() == VanillaGuiOverlay.EXPERIENCE_BAR.type()) {
            event.setCanceled(true);
            return;
        }
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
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
        int rgb = colorValue != null ? colorValue : 0xFFFFFF;
        int accent = 0xFF000000 | rgb;
        int dim = 0xFF000000 | ((rgb & 0xFEFEFE) >> 1);

        int x0 = g.guiWidth() / 2 - (SLOTS * SIZE) / 2;
        int y = g.guiHeight() - 22;
        int barWidth = SLOTS * SIZE;

        // ---- Barra de habilidades ----
        g.fill(x0 - 2, y - 2, x0 + barWidth + 2, y + SIZE + 2, 0xAA000000);
        List<Ability> abilities = Ability.forClass(pc);

        for (int i = 0; i < SLOTS; i++) {
            int sx = x0 + i * SIZE;
            g.fill(sx + 1, y + 1, sx + SIZE - 1, y + SIZE - 1, 0xFF2B2B2B);

            if (i < abilities.size()) {
                Ability a = abilities.get(i);
                boolean locked = ClientClassData.level < a.unlockLevel;

                RenderSystem.enableBlend();
                g.blit(a.icon, sx + 2, y + 2, SIZE - 4, SIZE - 4, 0.0F, 0.0F, 32, 32, 32, 32);

                if (locked) {
                    g.fill(sx + 2, y + 2, sx + SIZE - 2, y + SIZE - 2, 0xDD151515);
                    g.drawCenteredString(mc.font, String.valueOf(a.unlockLevel), sx + SIZE / 2, y + 6, 0xFF5555);
                } else {
                    long remaining = ClientClassData.cooldownRemainingTicks(a.ordinal());
                    if (remaining > 0) {
                        float fraction = Math.min(1.0F, remaining / (float) a.cooldown);
                        int h = (int) ((SIZE - 4) * fraction);
                        g.fill(sx + 2, y + 2, sx + SIZE - 2, y + 2 + h, 0xCC000000);
                        g.drawCenteredString(mc.font, formatTicks(remaining), sx + SIZE / 2, y + 6, 0xFFFFFF);
                    } else if (ClientClassData.energy < a.cost) {
                        g.fill(sx + 2, y + 2, sx + SIZE - 2, y + SIZE - 2, 0x99000000);
                    }
                }
                outline(g, sx + 1, y + 1, SIZE - 2, SIZE - 2, locked ? 0xFF555555 : accent);
            }
            g.drawString(mc.font, String.valueOf(i + 1), sx + 3, y + 3, 0xFFDDDDDD, true);
        }

        // ---- Barra de energia (Chroma / Pulse) ----
        if (pc.hasEnergy()) {
            int by = y - 12;
            g.fill(x0, by, x0 + barWidth, by + 9, 0xAA000000);
            float ratio = ClientClassData.maxEnergy <= 0 ? 0
                    : Math.min(1.0F, ClientClassData.energy / (float) ClientClassData.maxEnergy);
            g.fill(x0 + 1, by + 1, x0 + 1 + (int) ((barWidth - 2) * ratio), by + 8, dim);
            g.drawCenteredString(mc.font,
                    pc.energyName() + " " + ClientClassData.energy + "/" + ClientClassData.maxEnergy,
                    g.guiWidth() / 2, by + 1, 0xFFFFFF);
        }

        // ---- Nivel (esquerda) e XP (direita) ----
        String levelText = "Nv " + ClientClassData.level;
        g.drawString(mc.font, levelText, x0 - 8 - mc.font.width(levelText), y + 6, 0xFFFFFF, true);
        g.drawString(mc.font, "COMBATE", x0 + barWidth + 8, y, accent, true);
        String xpText = ClientClassData.level >= LevelManager.MAX_LEVEL ? "MAX"
                : "XP " + ClientClassData.xp + "/" + LevelManager.xpForNext(ClientClassData.level);
        g.drawString(mc.font, xpText, x0 + barWidth + 8, y + 11, 0xAAAAAA, true);

        // ---- Hotbar normal (vertical, canto inferior esquerdo): o scroll troca o slot ----
        int hx = 6;
        int hy = g.guiHeight() - 6 - 9 * 20;
        int selected = mc.player.getInventory().selected;
        g.fill(hx - 2, hy - 2, hx + 22, hy + 9 * 20 + 2, 0x88000000);
        for (int i = 0; i < 9; i++) {
            int sy = hy + i * 20;
            g.fill(hx, sy, hx + 20, sy + 20, i == selected ? 0xFF555555 : 0xFF2B2B2B);
            net.minecraft.world.item.ItemStack stack = mc.player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                g.renderItem(stack, hx + 2, sy + 2);
                g.renderItemDecorations(mc.font, stack, hx + 2, sy + 2);
            }
            if (i == selected) {
                outline(g, hx, sy, 20, 20, accent);
            }
        }

        // ---- Nome da habilidade que acabou de ser apertada ----
        int slot = ClientClassData.lastPressedSlot;
        if (slot >= 0 && slot < abilities.size()
                && System.currentTimeMillis() - ClientClassData.lastPressedMs < 2500) {
            Ability a = abilities.get(slot);
            String text = ClientClassData.level < a.unlockLevel
                    ? a.displayName + " - desbloqueia no n\u00edvel " + a.unlockLevel
                    : a.displayName + " - " + a.cost + " " + pc.energyName();
            g.drawCenteredString(mc.font, text, g.guiWidth() / 2, y - 26, 0xFFFFFF);
        }
    }

    /** Recarga restante: segundos inteiros (10s ou mais) ou com uma casa decimal (menos de 10s). */
    private static String formatTicks(long ticks) {
        if (ticks >= 200) {
            return String.valueOf((int) Math.ceil(ticks / 20.0));
        }
        int tenths = (int) Math.ceil(ticks / 2.0);
        return (tenths / 10) + "." + (tenths % 10);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
