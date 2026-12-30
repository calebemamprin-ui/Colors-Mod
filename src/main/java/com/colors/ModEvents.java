package com.colors;

import com.colors.capability.ModCapabilities;
import com.colors.capability.PlayerClassProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class ModEvents {

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(new ResourceLocation(ColorsMod.MODID, "player_class"), new PlayerClassProvider());
        }
    }

    // Mantem origem, nivel e XP depois de morrer
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(ModCapabilities.PLAYER_CLASS).ifPresent(oldData ->
                event.getEntity().getCapability(ModCapabilities.PLAYER_CLASS).ifPresent(newData ->
                        newData.copyFrom(oldData)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.setNoGravity(false); // seguranca: nunca ficar sem gravidade depois de relogar no meio do Impacto Trovejante
            ClassManager.applyAttributes(player);
            EnergyManager.fill(player);
            ClassManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassManager.applyAttributes(player);
            player.setHealth(player.getMaxHealth());
            EnergyManager.fill(player);
            ClassManager.sync(player);
        }
    }

    // Regenera Chroma/Pulse (a cada 5 ticks, so no servidor)
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && player.tickCount % 5 == 0) {
            EnergyManager.tick(player);
        }
    }
}
