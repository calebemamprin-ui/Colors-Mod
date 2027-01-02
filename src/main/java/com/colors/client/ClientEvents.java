package com.colors.client;

import com.colors.ColorsMod;
import com.colors.data.PlayerClass;
import com.colors.network.CastAbilityPacket;
import com.colors.network.ModNetwork;
import com.colors.network.HoldAbilityPacket;
import com.colors.network.PunchPacket;
import com.colors.network.SummonWeaponsPacket;
import com.colors.network.ToggleCombatPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ColorsMod.MODID, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();

        if (event.phase == TickEvent.Phase.START) {
            // No modo combate, as teclas 1-9 lancam a habilidade do slot (e nao trocam o item da mao)
            if (ClientClassData.combatMode && mc.player != null) {
                KeyMapping[] keys = mc.options.keyHotbarSlots;
                for (int i = 0; i < keys.length; i++) {
                    if (i == 0 && keys[0].isDown() && mc.screen == null && ClientClassData.current == PlayerClass.JET_HUMAN) {
                        ModNetwork.CHANNEL.sendToServer(new HoldAbilityPacket(0)); // segurar o laser
                    }
                    while (keys[i].consumeClick()) {
                        if (mc.screen == null) {
                            ClientClassData.lastPressedSlot = i;
                            ClientClassData.lastPressedMs = System.currentTimeMillis();
                            ModNetwork.CHANNEL.sendToServer(new CastAbilityPacket(i));
                        }
                    }
                }
            }
            return;
        }

        // Relogio do jogo usado pelas recargas das habilidades
        if (mc.level != null) {
            ClientClassData.clientTick = mc.level.getGameTime();
            WaterRun.tick(mc);
            RinClient.tick(mc);
        }

        // Tecla do modo combate
        while (ModKeys.COMBAT_MODE.consumeClick()) {
            if (mc.player != null && mc.screen == null && ClientClassData.current != PlayerClass.NONE) {
                ModNetwork.CHANNEL.sendToServer(new ToggleCombatPacket());
            }
        }

        while (ModKeys.SUMMON.consumeClick()) {
            if (mc.player != null && mc.screen == null && ClientClassData.current != PlayerClass.NONE) {
                ModNetwork.CHANNEL.sendToServer(new SummonWeaponsPacket());
            }
        }

        // Tela de escolha de origem
        if (ClientClassData.awaitingChoice && mc.player != null && mc.level != null && mc.screen == null) {
            mc.setScreen(new ClassSelectionScreen());
        }
    }

    // M1 no modo combate: vira soco
    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && ClientClassData.combatMode) {
            event.setCanceled(true);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.swing(InteractionHand.MAIN_HAND);
                ModNetwork.CHANNEL.sendToServer(new PunchPacket());
            }
        }
    }

    // No modo combate o scroll nao troca o item escondido da hotbar
    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientClassData.combatMode && mc.player != null && mc.screen == null) {
            event.setCanceled(true);
            mc.player.getInventory().swapPaint(event.getScrollDelta()); // scroll troca a hotbar normal
        }
    }

    // Quem tem uma origem pula um pouco mais alto, e o bonus cresce com o nivel
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getEntity() != mc.player || ClientClassData.current == PlayerClass.NONE) {
            return;
        }
        Vec3 m = mc.player.getDeltaMovement();
        if (ClientClassData.level >= 10) {
            // Pulos em sequencia: o 1o chega a 2 blocos, do 2o em diante a 3 blocos. Ficar um tempo sem pular zera a contagem.
            if (ClientClassData.clientTick - ClientClassData.lastJumpTick > 20) {
                ClientClassData.jumpStreak = 0;
            }
            ClientClassData.jumpStreak++;
            ClientClassData.lastJumpTick = ClientClassData.clientTick;
            double v = ClientClassData.jumpStreak == 1 ? 0.568 : 0.703;
            mc.player.setDeltaMovement(m.x, Math.max(m.y, v), m.z);
        } else {
            double bonus = Math.min(0.04 + ClientClassData.level * 0.002, 0.14);
            mc.player.setDeltaMovement(m.x, m.y + bonus, m.z);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientClassData.reset();
        RinData.reset();
    }
}
