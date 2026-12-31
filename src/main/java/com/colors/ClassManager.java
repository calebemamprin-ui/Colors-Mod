package com.colors;

import com.colors.capability.ModCapabilities;
import com.colors.capability.PlayerClassData;
import com.colors.client.ClientClassData;
import com.colors.data.PlayerClass;
import com.colors.item.ModItems;
import com.colors.network.ModNetwork;
import com.colors.network.SyncClassPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class ClassManager {
    private static final UUID HEALTH_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100001");
    private static final UUID ARMOR_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100002");
    private static final UUID TOUGHNESS_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100003");
    private static final UUID KNOCKBACK_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100004");
    private static final UUID DAMAGE_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100005");
    private static final UUID SPEED_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100006");
    private static final UUID LEVEL_SPEED_ID = UUID.fromString("5b1c0a10-6f0e-4c1a-9d11-0000c0100007");

    public static PlayerClassData getData(Player player) {
        return player.getCapability(ModCapabilities.PLAYER_CLASS).orElse(null);
    }

    public static PlayerClass getPlayerClass(Player player) {
        PlayerClassData data = getData(player);
        return data == null ? PlayerClass.NONE : data.getPlayerClass();
    }

    public static void setPlayerClass(Player player, PlayerClass playerClass) {
        PlayerClassData data = getData(player);
        if (data != null) {
            data.setPlayerClass(playerClass);
        }
    }

    /** Vale tanto no servidor (capability) quanto no cliente (dados sincronizados). */
    public static boolean isCombatMode(Player player) {
        if (player.level().isClientSide()) {
            return ClientClassData.combatMode;
        }
        PlayerClassData data = getData(player);
        return data != null && data.isCombatMode();
    }

    /** Armas do Red imbuidas com fogo (habilidade Imbuir Chamas). */
    public static boolean isImbued(Player player) {
        PlayerClassData data = getData(player);
        return data != null && player.level().getGameTime() < data.getImbueEnd();
    }

    /** Blue em Sobrecarga (velocidade extrema e municao eletrica). */
    public static boolean isOvercharged(Player player) {
        PlayerClassData data = getData(player);
        return data != null && player.level().getGameTime() < data.getOverchargeEnd();
    }

    public static void toggleCombatMode(ServerPlayer player) {
        PlayerClassData data = getData(player);
        if (data == null || data.getPlayerClass() == PlayerClass.NONE) {
            return;
        }
        boolean now = !data.isCombatMode();
        data.setCombatMode(now);
        data.setComboStep(0);
        sync(player);
        player.displayClientMessage(Component.literal(now ? "Modo combate: ATIVADO" : "Modo combate: desativado"), true);
    }

    /** Escolha feita pelo jogador (so vale se ele ainda nao tem origem). */
    public static void choose(ServerPlayer player, PlayerClass chosen) {
        if (getPlayerClass(player) == PlayerClass.NONE && chosen != PlayerClass.NONE) {
            setPlayerClass(player, chosen);
            applyAttributes(player);
            player.setHealth(player.getMaxHealth());
            EnergyManager.fill(player);
            player.sendSystemMessage(Component.literal("Voc\u00ea agora \u00e9 ").append(chosen.coloredName()).append("!"));
        }
        sync(player);
    }

    /** Entrega as armas da origem (Red: espada e escudo, Blue: pistola). Tambem usado por /colors kit. */
    public static void giveStarterItems(ServerPlayer player) {
        PlayerClass pc = getPlayerClass(player);
        if (pc == PlayerClass.RED) {
            give(player, new ItemStack(ModItems.RED_SWORD.get()));
            give(player, new ItemStack(ModItems.RED_SHIELD.get()));
        } else if (pc == PlayerClass.BLUE) {
            give(player, new ItemStack(ModItems.BLUE_GUN.get()));
        } else if (pc == PlayerClass.GREEN) {
            give(player, new ItemStack(ModItems.GREEN_AXE.get()));
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Usado pelo comando de teste. */
    public static void reset(ServerPlayer player) {
        setPlayerClass(player, PlayerClass.NONE);
        PlayerClassData data = getData(player);
        if (data != null) {
            data.setCombatMode(false);
            data.setComboStep(0);
            data.setLevel(1);
            data.setXp(0);
            data.setEnergy(0);
        }
        applyAttributes(player);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PlayerClassData data = getData(player);
        if (data == null) {
            return;
        }
        data.setLastSyncedEnergy((int) data.getEnergy());
        ModNetwork.sendToPlayer(player, new SyncClassPacket(
                data.getPlayerClass().ordinal(), data.isCombatMode(), data.getLevel(), data.getXp(),
                (int) data.getEnergy(), EnergyManager.maxEnergy(data)));
    }

    public static void applyAttributes(ServerPlayer player) {
        PlayerClass c = getPlayerClass(player);
        apply(player, Attributes.MAX_HEALTH, HEALTH_ID, "Colors vida", c.health, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.ARMOR, ARMOR_ID, "Colors armadura", c.armor, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, "Colors toughness", c.toughness, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, "Colors knockback", c.knockbackResistance, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.ATTACK_DAMAGE, DAMAGE_ID, "Colors dano", c.damage, AttributeModifier.Operation.ADDITION);
        apply(player, Attributes.MOVEMENT_SPEED, SPEED_ID, "Colors velocidade", c.speed, AttributeModifier.Operation.MULTIPLY_BASE);
        // Velocidade extra por nivel: +1,2% por nivel (maximo +60%)
        PlayerClassData levelData = getData(player);
        double levelSpeed = (levelData == null || c == PlayerClass.NONE) ? 0 : Math.min(0.6, levelData.getLevel() * 0.012);
        apply(player, Attributes.MOVEMENT_SPEED, LEVEL_SPEED_ID, "Colors velocidade nivel", levelSpeed, AttributeModifier.Operation.MULTIPLY_BASE);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void apply(Player player, Attribute attribute, UUID id, String name, double amount,
                              AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (amount != 0) {
            instance.addPermanentModifier(new AttributeModifier(id, name, amount, operation));
        }
    }
}
