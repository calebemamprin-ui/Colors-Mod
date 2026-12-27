package com.colors.client;

import com.colors.ColorsMod;
import com.colors.data.PlayerClass;
import com.colors.network.CastAbilityPacket;
import com.colors.network.ModNetwork;
import com.colors.network.PunchPacket;
import com.colors.network.ToggleCombatPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
        }

        // Tecla do modo combate
        while (ModKeys.COMBAT_MODE.consumeClick()) {
            if (mc.player != null && mc.screen == null && ClientClassData.current != PlayerClass.NONE) {
                ModNetwork.CHANNEL.sendToServer(new ToggleCombatPacket());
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
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientClassData.reset();
    }
}
