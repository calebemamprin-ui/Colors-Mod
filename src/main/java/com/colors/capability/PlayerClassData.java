package com.colors.capability;

import com.colors.data.PlayerClass;
import net.minecraft.nbt.CompoundTag;

public class PlayerClassData {
    // Salvo no personagem
    private PlayerClass playerClass = PlayerClass.NONE;

    // Temporario (nao salva, volta ao padrao ao entrar no mundo / renascer)
    private boolean combatMode = false;
    private int comboStep = 0;
    private long lastPunchTime = -1000;
    private long nextPunchTime = 0;

    public PlayerClass getPlayerClass() { return playerClass; }
    public void setPlayerClass(PlayerClass playerClass) { this.playerClass = playerClass; }

    public boolean isCombatMode() { return combatMode; }
    public void setCombatMode(boolean combatMode) { this.combatMode = combatMode; }

    public int getComboStep() { return comboStep; }
    public void setComboStep(int comboStep) { this.comboStep = comboStep; }

    public long getLastPunchTime() { return lastPunchTime; }
    public void setLastPunchTime(long lastPunchTime) { this.lastPunchTime = lastPunchTime; }

    public long getNextPunchTime() { return nextPunchTime; }
    public void setNextPunchTime(long nextPunchTime) { this.nextPunchTime = nextPunchTime; }

    public void copyFrom(PlayerClassData other) {
        this.playerClass = other.playerClass;
    }

    public void save(CompoundTag tag) {
        tag.putInt("PlayerClass", playerClass.ordinal());
    }

    public void load(CompoundTag tag) {
        this.playerClass = PlayerClass.fromId(tag.getInt("PlayerClass"));
    }
}
