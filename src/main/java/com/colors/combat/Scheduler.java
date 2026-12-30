package com.colors.combat;

import com.colors.ColorsMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntPredicate;

/** Executa uma acao todo tick (depois de um atraso) ate ela devolver false. Serve para ataques que nao sao instantaneos. */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class Scheduler {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private static class Task {
        final ServerLevel level;
        int delay;
        final IntPredicate step;
        int k = 0;

        Task(ServerLevel level, int delay, IntPredicate step) {
            this.level = level;
            this.delay = delay;
            this.step = step;
        }
    }

    /** step recebe 0, 1, 2... (um por tick). Devolva true para continuar e false para parar. */
    public static void repeat(ServerLevel level, int delay, IntPredicate step) {
        PENDING.add(new Task(level, delay, step));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel) event.level;
        if (!PENDING.isEmpty()) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            if (t.level != level) {
                continue;
            }
            if (t.delay > 0) {
                t.delay--;
                continue;
            }
            boolean again;
            try {
                again = t.step.test(t.k++);
            } catch (RuntimeException e) {
                again = false;
            }
            if (!again) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TASKS.clear();
        PENDING.clear();
    }
}
