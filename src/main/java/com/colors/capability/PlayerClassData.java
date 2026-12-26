package com.colors.capability;

import com.colors.data.PlayerClass;
import net.minecraft.nbt.CompoundTag;

public class PlayerClassData {
    private PlayerClass playerClass = PlayerClass.NONE;

    public PlayerClass getPlayerClass() {
        return playerClass;
    }

    public void setPlayerClass(PlayerClass playerClass) {
        this.playerClass = playerClass;
    }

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
