package com.colors.client;

import com.colors.ColorsMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;

/** Visual das marcas do Rin: particulas SO no cliente dele (ninguem mais ve) e a seta do Localizar. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID, value = Dist.CLIENT)
public class RinClient {
    private static final ParticleOptions YELLOW = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.2F);
    private static final ParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 1.2F);
    private static final ParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.05F, 0.05F, 0.05F), 1.2F);

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }
        long now = ClientClassData.clientTick;
        if (!RinData.MARKS.isEmpty()) {
            Iterator<Map.Entry<Integer, long[]>> it = RinData.MARKS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Integer, long[]> en = it.next();
                Entity e = level.getEntity(en.getKey());
                long[] m = en.getValue();
                if (e == null || !e.isAlive() || now >= m[0]) {
                    it.remove();
                    continue;
                }
                double cy = e.getY() + e.getBbHeight() * 0.6;
                double base = now * 0.4;
                for (int i = 0; i < 3; i++) { // anel girando: o "alvo" no ponto fraco
                    double ang = base + i * 2.094;
                    level.addParticle(m[1] == 2 ? RED : YELLOW, e.getX() + Math.cos(ang) * 0.45, cy,
                            e.getZ() + Math.sin(ang) * 0.45, 0, 0, 0);
                }
                if (m[1] == 2) {
                    level.addParticle(BLACK, e.getX(), cy, e.getZ(), 0, 0, 0);
                }
                if (now % 4 == 0) {
                    level.addParticle(ParticleTypes.END_ROD, e.getX(), cy + 0.3, e.getZ(), 0, 0.05, 0);
                }
            }
        }
        if (RinData.ground) {
            if (now >= RinData.gEnd) {
                RinData.ground = false;
            } else {
                for (int i = 0; i < 10; i++) {
                    double a = level.random.nextDouble() * 2 * Math.PI;
                    double r = Math.sqrt(level.random.nextDouble()) * RinData.gr;
                    double x = RinData.gx + 0.5 + Math.cos(a) * r;
                    double z = RinData.gz + 0.5 + Math.sin(a) * r;
                    double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z)) + 0.1;
                    level.addParticle(YELLOW, x, y, z, 0, 0.02, 0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (!RinData.marker || event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) {
            return;
        }
        double dx = RinData.mx + 0.5 - p.getX();
        double dz = RinData.mz + 0.5 - p.getZ();
        double dist = Math.hypot(dx, dz);
        if (dist < 8 || ClientClassData.clientTick > RinData.markerEnd) {
            RinData.marker = false; // chegou (ou expirou)
            return;
        }
        double rel = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot());
        GuiGraphics g = event.getGuiGraphics();
        int cx = g.guiWidth() / 2;
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, 34, 0);
        ps.mulPose(Axis.ZP.rotationDegrees((float) rel)); // a seta aponta para o alvo
        for (int i = 0; i < 6; i++) {
            g.fill(-i, -10 + i, i + 1, -9 + i, 0xFFFFD020);
        }
        g.fill(-1, -4, 2, 8, 0xFFFFD020);
        ps.popPose();
        g.drawCenteredString(mc.font, RinData.label + "  X: " + RinData.mx + "  Z: " + RinData.mz + "  (" + (int) dist + "m)",
                cx, 46, 0xFFFFD020);
    }
}
