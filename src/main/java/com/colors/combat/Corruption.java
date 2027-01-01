package com.colors.combat;

import com.colors.ColorsMod;
import com.colors.particle.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Corrupcao do Byn: deixa a criatura atordoada (nao anda, nao ataca) e CEGA por no maximo 2 segundos.
 * Depois de acabar, ela fica 3s imune a nova corrupcao (para nao ser atordoada para sempre).
 */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class Corruption {
    private static final UUID MOVE_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100201");
    private static final UUID ATTACK_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100202");

    private static class Stun {
        long start;
        long end;
        boolean noAi;
    }

    private static final Map<LivingEntity, Stun> ACTIVE = new HashMap<>();
    private static final Map<LivingEntity, Long> IMMUNE = new HashMap<>();

    public static void corrupt(LivingEntity e, int ticks) {
        if (!(e.level() instanceof ServerLevel) || !e.isAlive()) {
            return;
        }
        ServerLevel level = (ServerLevel) e.level();
        long now = level.getGameTime();
        int t = Math.min(ticks, 40); // maximo 2 segundos
        Stun s = ACTIVE.get(e);
        if (s == null) {
            Long imm = IMMUNE.get(e);
            if (imm != null && now < imm) {
                return;
            }
            s = new Stun();
            s.start = now;
            s.end = now + t;
            ACTIVE.put(e, s);
            set(e, Attributes.MOVEMENT_SPEED, MOVE_ID, -1.0);
            if (e instanceof Player) {
                set(e, Attributes.ATTACK_SPEED, ATTACK_ID, -0.95);
            }
            if (e instanceof Mob && !((Mob) e).isNoAi()) {
                ((Mob) e).setNoAi(true);
                s.noAi = true;
            }
        } else {
            s.end = Math.min(Math.max(s.end, now + t), s.start + 40);
        }
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) Math.max(1, s.end - now), 0, false, false));
        level.sendParticles(ModParticles.CORRUPT_BIG.get(), e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 8, 0.4, 0.5, 0.4, 0.05);
    }

    private static void set(LivingEntity e, Attribute attribute, UUID id, double amount) {
        AttributeInstance inst = e.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (inst.getModifier(id) != null) {
            inst.removeModifier(id);
        }
        if (amount != 0) {
            inst.addTransientModifier(new AttributeModifier(id, "Colors corrupcao", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static void restore(LivingEntity e, Stun s) {
        set(e, Attributes.MOVEMENT_SPEED, MOVE_ID, 0);
        set(e, Attributes.ATTACK_SPEED, ATTACK_ID, 0);
        if (s.noAi && e instanceof Mob) {
            ((Mob) e).setNoAi(false);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel) || ACTIVE.isEmpty()) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        long now = level.getGameTime();
        Iterator<Map.Entry<LivingEntity, Stun>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<LivingEntity, Stun> en = it.next();
            LivingEntity e = en.getKey();
            if (e.level() != level) {
                continue;
            }
            if (now >= en.getValue().end || !e.isAlive()) {
                restore(e, en.getValue());
                IMMUNE.put(e, now + 60);
                it.remove();
            } else if (now % 2 == 0) {
                level.sendParticles(ModParticles.CORRUPT.get(), e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 4, 0.4, 0.6, 0.4, 0.03);
                level.sendParticles(Effects.BLACK_DUST, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 1, 0.3, 0.5, 0.3, 0.0);
            }
        }
        IMMUNE.values().removeIf(t -> now > t + 20);
    }

    /** Antes de salvar/fechar o mundo: devolve a IA das criaturas atordoadas (para nao ficarem paradas para sempre). */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<LivingEntity, Stun> en : ACTIVE.entrySet()) {
            restore(en.getKey(), en.getValue());
        }
        ACTIVE.clear();
        IMMUNE.clear();
    }
}
