package com.colors.combat;

import com.colors.ClassManager;
import com.colors.ColorsMod;
import com.colors.capability.PlayerClassData;
import com.colors.data.PlayerClass;
import com.colors.particle.ModParticles;
import com.colors.item.RedShieldItem;
import com.colors.item.RedSwordItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Particulas continuas dos efeitos temporarios (a cada 2 ticks, so no servidor). */
@Mod.EventBusSubscriber(modid = ColorsMod.MODID)
public class AuraEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        if (player.tickCount % 2 != 0) {
            return;
        }
        PlayerClassData data = ClassManager.getData(player);
        if (data == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();

        // Red e imune a fogo: nao fica pegando fogo
        if (data.getPlayerClass() == PlayerClass.RED && player.isOnFire()) {
            player.clearFire();
        }

        // Armas do Red imbuidas: chamas na espada e no escudo
        if (now < data.getImbueEnd()) {
            Item main = player.getMainHandItem().getItem();
            Item off = player.getOffhandItem().getItem();
            Vec3 look = player.getLookAngle();
            Vec3[] b = Effects.basis(look);
            if (main instanceof RedSwordItem || off instanceof RedSwordItem) {
                Vec3 hand = player.getEyePosition().add(look.scale(0.8)).add(b[0].scale(0.35)).add(0, -0.4, 0);
                for (int i = 0; i < 2; i++) {
                    double t = level.random.nextDouble() * 1.4;
                    Vec3 p = hand.add(look.scale(t * 0.6)).add(0, t * 0.7, 0);
                    level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                    level.sendParticles(ModParticles.FIRE_PUFF.get(), p.x, p.y, p.z, 1, 0.08, 0.08, 0.08, 0.0);
                }
                level.sendParticles(Effects.FIRE_DUST, hand.x, hand.y + 0.4, hand.z, 1, 0.1, 0.3, 0.1, 0.0);
            }
            if (main instanceof RedShieldItem || off instanceof RedShieldItem) {
                Vec3 side = player.getEyePosition().add(look.scale(0.7)).add(b[0].scale(-0.4)).add(0, -0.5, 0);
                level.sendParticles(ParticleTypes.FLAME, side.x, side.y, side.z, 2, 0.15, 0.25, 0.15, 0.0);
            }
        }

        // Sobrecarga do Blue: faiscas e pequenos raios em volta do corpo
        if (now < data.getOverchargeEnd()) {
            Vec3 c = player.position().add(0, 1.0, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 4, 0.45, 0.8, 0.45, 0.0);
            if (level.random.nextInt(6) == 0) {
                Vec3 target = c.add((level.random.nextDouble() - 0.5) * 2.4, (level.random.nextDouble() - 0.5) * 1.6,
                        (level.random.nextDouble() - 0.5) * 2.4);
                Effects.lightning(level, c, target, 0.3);
            }
        }

        // Absorcao do Green: esfera de vento em volta do corpo
        if (now < data.getAbsorbEnd()) {
            Effects.sphere(level, player.position().add(0, 1.0, 0), 1.4 + data.getAbsorbCharge() * 0.012,
                    8 + (int) (data.getAbsorbCharge() / 6), Effects.WIND_DUST);
        }

        // Bolha Protetora do Blue
        if (now < data.getBubbleEnd()) {
            Vec3 c = player.position().add(0, 1.0, 0);
            Effects.sphere(level, c, 1.5, 8, ParticleTypes.BUBBLE);
            Effects.sphere(level, c, 1.6, 4, Effects.WATER_DUST);
        }
    }
}
