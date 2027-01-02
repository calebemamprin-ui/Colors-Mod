package com.colors.capability;

import com.colors.data.Ability;
import com.colors.data.PlayerClass;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerClassData {
    // ---- Salvo no personagem ----
    private PlayerClass playerClass = PlayerClass.NONE;
    private int level = 1;
    private int xp = 0;

    // ---- Temporario (nao salva) ----
    private boolean combatMode = false;
    private int comboStep = 0;
    private long lastPunchTime = -1000;
    private long nextPunchTime = 0;
    private float energy = 0;
    private int lastSyncedEnergy = -1;
    private long imbueEnd = 0;
    private long overchargeEnd = 0;
    private long bubbleEnd = 0;
    private final long[] cooldownEnd = new long[Ability.values().length];

    public PlayerClass getPlayerClass() { return playerClass; }
    public void setPlayerClass(PlayerClass playerClass) { this.playerClass = playerClass; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public int getXp() { return xp; }
    public void setXp(int xp) { this.xp = xp; }

    public boolean isCombatMode() { return combatMode; }
    public void setCombatMode(boolean combatMode) { this.combatMode = combatMode; }

    public int getComboStep() { return comboStep; }
    public void setComboStep(int comboStep) { this.comboStep = comboStep; }

    public long getLastPunchTime() { return lastPunchTime; }
    public void setLastPunchTime(long lastPunchTime) { this.lastPunchTime = lastPunchTime; }

    public long getNextPunchTime() { return nextPunchTime; }
    public void setNextPunchTime(long nextPunchTime) { this.nextPunchTime = nextPunchTime; }

    public float getEnergy() { return energy; }
    public void setEnergy(float energy) { this.energy = energy; }

    public int getLastSyncedEnergy() { return lastSyncedEnergy; }
    public void setLastSyncedEnergy(int lastSyncedEnergy) { this.lastSyncedEnergy = lastSyncedEnergy; }

    public long getImbueEnd() { return imbueEnd; }
    public void setImbueEnd(long imbueEnd) { this.imbueEnd = imbueEnd; }

    public long getOverchargeEnd() { return overchargeEnd; }
    public void setOverchargeEnd(long overchargeEnd) { this.overchargeEnd = overchargeEnd; }

    public long getBubbleEnd() { return bubbleEnd; }
    public void setBubbleEnd(long bubbleEnd) { this.bubbleEnd = bubbleEnd; }

    private UUID lastTarget = null;    // ultima criatura que o jogador atacou
    private long lastTargetTick = 0;

    public UUID getLastTarget() { return lastTarget; }
    public void setLastTarget(UUID lastTarget) { this.lastTarget = lastTarget; }
    public long getLastTargetTick() { return lastTargetTick; }
    public void setLastTargetTick(long lastTargetTick) { this.lastTargetTick = lastTargetTick; }

    private int shieldHits = 0;
    private long lastBlockTick = 0;
    private long weaponLockEnd = 0;
    public int getShieldHits() { return shieldHits; }
    public void setShieldHits(int shieldHits) { this.shieldHits = shieldHits; }
    public long getLastBlockTick() { return lastBlockTick; }
    public void setLastBlockTick(long lastBlockTick) { this.lastBlockTick = lastBlockTick; }
    public long getWeaponLockEnd() { return weaponLockEnd; }
    public void setWeaponLockEnd(long weaponLockEnd) { this.weaponLockEnd = weaponLockEnd; }

    private int holdSlot = -1;      // habilidade segurada (laser do Jet Human)
    private long holdTick = 0;
    private long laserStart = 0;
    public int getHoldSlot() { return holdSlot; }
    public void setHoldSlot(int holdSlot) { this.holdSlot = holdSlot; }
    public long getHoldTick() { return holdTick; }
    public void setHoldTick(long holdTick) { this.holdTick = holdTick; }
    public long getLaserStart() { return laserStart; }
    public void setLaserStart(long laserStart) { this.laserStart = laserStart; }

    // Rin: criaturas marcadas (id -> {fim, tipo}; tipo 1 = ponto fraco, 2 = Zero Breaker) e chao marcado
    private final Map<UUID, long[]> marks = new HashMap<>();
    private BlockPos groundCenter = null;
    private int groundRadius = 0;
    private long groundEnd = 0;
    public void mark(UUID id, long end, int type) { marks.put(id, new long[]{end, type}); }
    public int markType(UUID id, long now) {
        long[] m = marks.get(id);
        if (m == null) { return 0; }
        if (now >= m[0]) { marks.remove(id); return 0; }
        return (int) m[1];
    }
    public BlockPos getGroundCenter() { return groundCenter; }
    public void setGroundCenter(BlockPos groundCenter) { this.groundCenter = groundCenter; }
    public int getGroundRadius() { return groundRadius; }
    public void setGroundRadius(int groundRadius) { this.groundRadius = groundRadius; }
    public long getGroundEnd() { return groundEnd; }
    public void setGroundEnd(long groundEnd) { this.groundEnd = groundEnd; }

    private boolean jetFly = false;
    public boolean isJetFly() { return jetFly; }
    public void setJetFly(boolean jetFly) { this.jetFly = jetFly; }

    private float lastExhaustion = 0;
    public float getLastExhaustion() { return lastExhaustion; }
    public void setLastExhaustion(float lastExhaustion) { this.lastExhaustion = lastExhaustion; }

    private float zbBonus = 0;   // bonus de chance do Zero Breaker (sobe a cada soco acertado)
    public float getZbBonus() { return zbBonus; }
    public void setZbBonus(float zbBonus) { this.zbBonus = zbBonus; }

    private float absorbCharge = 0;
    public float getAbsorbCharge() { return absorbCharge; }
    public void setAbsorbCharge(float absorbCharge) { this.absorbCharge = absorbCharge; }

    private long absorbEnd = 0;
    public long getAbsorbEnd() { return absorbEnd; }
    public void setAbsorbEnd(long absorbEnd) { this.absorbEnd = absorbEnd; }

    private int leapPhase = 0;       // 0 = nada, 1 = subindo, 2 = em voo
    private long leapStart = 0;
    private long leapLaunch = 0;
    private double leapMaxY = 0;

    public int getLeapPhase() { return leapPhase; }
    public void setLeapPhase(int leapPhase) { this.leapPhase = leapPhase; }
    public long getLeapStart() { return leapStart; }
    public void setLeapStart(long leapStart) { this.leapStart = leapStart; }
    public long getLeapLaunch() { return leapLaunch; }
    public void setLeapLaunch(long leapLaunch) { this.leapLaunch = leapLaunch; }
    public double getLeapMaxY() { return leapMaxY; }
    public void setLeapMaxY(double leapMaxY) { this.leapMaxY = leapMaxY; }

    public long getCooldownEnd(int abilityId) {
        return (abilityId >= 0 && abilityId < cooldownEnd.length) ? cooldownEnd[abilityId] : 0;
    }

    public void setCooldownEnd(int abilityId, long time) {
        if (abilityId >= 0 && abilityId < cooldownEnd.length) {
            cooldownEnd[abilityId] = time;
        }
    }

    public void copyFrom(PlayerClassData other) {
        this.playerClass = other.playerClass;
        this.level = other.level;
        this.xp = other.xp;
    }

    public void save(CompoundTag tag) {
        tag.putInt("PlayerClass", playerClass.ordinal());
        tag.putInt("Level", level);
        tag.putInt("Xp", xp);
    }

    public void load(CompoundTag tag) {
        this.playerClass = PlayerClass.fromId(tag.getInt("PlayerClass"));
        this.level = Math.max(1, tag.getInt("Level"));
        this.xp = Math.max(0, tag.getInt("Xp"));
    }
}
