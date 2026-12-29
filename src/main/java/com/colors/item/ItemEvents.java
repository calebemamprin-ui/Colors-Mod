package com.colors.item;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.capability.PlayerClassData;
import com.colors.combat.Effects;
import com.colors.combat.WeaponManager;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class ItemEvents {

    // Enquanto bloqueia com o Escudo Vermelho, uma barreira magica vermelha aparece na frente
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
            // Chamas na barreira so quando o escudo esta imbuido
            if (ClassManager.isImbued(player)) {
                level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 2, 0.35, 0.45, 0.1, 0.0);
            }
        }
    }

    // O escudo e comum; so queima quem bate nele quando esta imbuido
    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        LivingEntity blocker = event.getEntity();
        if (!(blocker.getUseItem().getItem() instanceof RedShieldItem) || !(blocker instanceof Player)) {
            return;
        }
        if (blocker instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer) blocker;
            PlayerClassData d = ClassManager.getData(sp);
            if (d != null) {
                int lvl = d.getLevel();
                // Ataque FORTE (dano alto, como o sonic boom do Warden ou o Impacto Trovejante): o escudo quebra
                if (event.getBlockedDamage() >= 9.0 + lvl * 0.6) {
                    event.setCanceled(true);
                    WeaponManager.breakShield(sp, d);
                    return;
                }
                // Limite de bloqueios antes da recarga: 1 + nivel/3 (nivel 1 = 1, nivel 3 = 2, nivel 6 = 3...)
                long now = sp.level().getGameTime();
                if (now - d.getLastBlockTick() > 200) {
                    d.setShieldHits(0);
                }
                d.setLastBlockTick(now);
                d.setShieldHits(d.getShieldHits() + 1);
                if (d.getShieldHits() >= Math.min(1 + lvl / 3, 12)) {
                    d.setShieldHits(0);
                    Item shield = sp.getUseItem().getItem();
                    sp.getServer().execute(() -> {
                        sp.getCooldowns().addCooldown(shield, 100);
                        sp.stopUsingItem();
                    });
                    sp.displayClientMessage(net.minecraft.network.chat.Component.literal("Escudo em recarga (5s)"), true);
                }
            }
        }
        if (blocker.level() instanceof ServerLevel level) {
            Vec3 pos = blocker.getEyePosition().add(blocker.getLookAngle().scale(1.0));
            level.sendParticles(Effects.RED_DUST, pos.x, pos.y - 0.3, pos.z, 15, 0.4, 0.5, 0.4, 0.0);
            if (ClassManager.isImbued((Player) blocker)) {
                if (event.getDamageSource().getEntity() instanceof LivingEntity attacker) {
                    attacker.setSecondsOnFire(4);
                    attacker.knockback(0.5, blocker.getX() - attacker.getX(), blocker.getZ() - attacker.getZ());
                }
                level.sendParticles(Effects.FIRE_DUST, pos.x, pos.y - 0.3, pos.z, 20, 0.4, 0.5, 0.4, 0.05);
                level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y - 0.3, pos.z, 10, 0.3, 0.4, 0.3, 0.08);
                level.playSound(null, blocker.getX(), blocker.getY(), blocker.getZ(),
                        SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
            }
        }
    }

    // As armas invocadas somem quando o jogador morre (nao caem no chao) e nao podem ser jogadas fora
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) {
            event.getDrops().removeIf(e -> WeaponManager.isSummonedWeapon(e.getItem()));
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (WeaponManager.isSummonedWeapon(event.getEntity().getItem())) {
            event.setCanceled(true);
        }
    }
}
