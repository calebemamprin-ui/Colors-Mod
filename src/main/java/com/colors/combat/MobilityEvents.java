package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.LevelManager;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Mobilidade: quem tem origem toma menos dano de queda (cresce com o nivel) e, de nivel 5 em diante, quebra o chao ao cair de alto. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class MobilityEvents {

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        PlayerClassData data = ClassManager.getData(player);
        if (data == null || data.getPlayerClass() == PlayerClass.NONE) {
            return;
        }
        int lvl = data.getLevel();
        float dist = event.getDistance();
        // Altura segura maior: +4 blocos e mais 0,25 por nivel (maximo +12). Dano so em quedas realmente altas.
        event.setDistance(Math.max(0.0F, dist - (float) Math.min(4.0 + lvl * 0.25, 12.0)));
        // -6% de dano por nivel (nivel 5 = -30%, nivel 15 ou mais = -90%)
        event.setDamageMultiplier(event.getDamageMultiplier() * (float) (1.0 - Math.min(0.9, lvl * 0.06)));

        if (lvl >= 5 && dist > 6.0F) {
            ServerLevel level = player.serverLevel();
            double radius = Math.min(Math.min(1.0 + (dist - 6.0) / 6.0, 1.0 + lvl * 0.04), 3.5);
            double power = LevelManager.destructionPower(lvl) * 0.5;
            Vec3 pos = player.position();
            DestructionHelper.destroySphere(level, player, pos.add(0, -0.3, 0), radius, power);
            Effects.shockwave(level, pos.add(0, 0.2, 0), radius * 1.5, 24, ParticleTypes.CLOUD);
            Effects.burst(level, pos.add(0, 0.3, 0), ParticleTypes.CLOUD, 15, radius * 0.5, 0.1);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.5F, 1.4F);
        }
    }
}
