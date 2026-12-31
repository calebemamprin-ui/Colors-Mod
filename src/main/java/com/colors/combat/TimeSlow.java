package com.colors.combat;

import com.colors.ColorsMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Tempo levemente lento em volta do Blue durante a Sobrecarga (todos menos ele).
 * A lentidao cresce com o nivel do Blue (8% no nivel 1 ate 45%). Os efeitos expiram sozinhos se o Blue parar de renovar.
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class TimeSlow {
    private static final UUID MOVE_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100101");
    private static final UUID ATTACK_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100102");
    private static final Map<LivingEntity, Long> ACTIVE = new HashMap<>();

    public static double radius(int lvl) {
        return Math.min(8.0 + lvl * 0.1, 14.0);
    }

    /** Chamado a cada 2 ticks pelo Blue em Sobrecarga. */
    public static void apply(ServerLevel level, ServerPlayer blue, int lvl) {
        double radius = radius(lvl);
        double slow = Math.min(0.45, 0.08 + 0.004 * lvl);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, blue.getBoundingBox().inflate(radius),
                x -> x != blue && x.isAlive() && x.distanceToSqr(blue) <= radius * radius)) {
            set(e, Attributes.MOVEMENT_SPEED, MOVE_ID, -slow);
            if (e instanceof Player) {
                set(e, Attributes.ATTACK_SPEED, ATTACK_ID, -slow);
            }
            ACTIVE.put(e, level.getGameTime() + 6);
        }
        if (blue.tickCount % 10 == 0) {
            Effects.ring(level, blue.position().add(0, 0.1, 0), radius, 28, Effects.LIGHTNING_DUST);
        }
    }

    private static void set(LivingEntity e, Attribute attribute, UUID id, double amount) {
        AttributeInstance inst = e.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        AttributeModifier cur = inst.getModifier(id);
        if (amount == 0) {
            if (cur != null) {
                inst.removeModifier(id);
            }
            return;
        }
        if (cur != null && Math.abs(cur.getAmount() - amount) < 1.0E-6) {
            return;
        }
        if (cur != null) {
            inst.removeModifier(id);
        }
        inst.addTransientModifier(new AttributeModifier(id, "Colors tempo lento", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel) || ACTIVE.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        long now = level.getGameTime();
        Iterator<Map.Entry<LivingEntity, Long>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, Long> en = it.next();
            LivingEntity e = en.getKey();
            if (e.level() != level) {
                continue;
            }
            if (now > en.getValue() || !e.isAlive()) {
                set(e, Attributes.MOVEMENT_SPEED, MOVE_ID, 0);
                set(e, Attributes.ATTACK_SPEED, ATTACK_ID, 0);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
