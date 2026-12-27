package com.colors.item;

import com.colors.ColorsMod;
import com.colors.combat.Effects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class ItemEvents {

    // Enquanto bloqueia com o Escudo Vermelho, uma barreira de particulas aparece na frente
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        if (player.tickCount % 3 != 0) {
            return;
        }
        if (player.isBlocking() && player.getUseItem().getItem() instanceof RedShieldItem) {
            ServerLevel level = player.serverLevel();
            Vec3 center = player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(0, -0.35, 0);
            level.sendParticles(Effects.RED_DUST, center.x, center.y, center.z, 8, 0.45, 0.55, 0.12, 0.0);
            level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 1, 0.35, 0.45, 0.1, 0.0);
        }
    }

    // Quem bate no escudo leva fogo e e empurrado
    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        LivingEntity blocker = event.getEntity();
        if (!(blocker.getUseItem().getItem() instanceof RedShieldItem)) {
            return;
        }
        if (event.getDamageSource().getEntity() instanceof LivingEntity attacker) {
            attacker.setSecondsOnFire(3);
            attacker.knockback(0.5, blocker.getX() - attacker.getX(), blocker.getZ() - attacker.getZ());
        }
        if (blocker.level() instanceof ServerLevel level) {
            Vec3 pos = blocker.getEyePosition().add(blocker.getLookAngle().scale(1.0));
            level.sendParticles(Effects.FIRE_DUST, pos.x, pos.y - 0.3, pos.z, 20, 0.4, 0.5, 0.4, 0.05);
            level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y - 0.3, pos.z, 10, 0.3, 0.4, 0.3, 0.08);
            level.playSound(null, blocker.getX(), blocker.getY(), blocker.getZ(),
                    SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
    }
}
