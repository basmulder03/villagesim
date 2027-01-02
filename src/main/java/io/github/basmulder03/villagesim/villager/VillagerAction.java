package io.github.basmulder03.villagesim.villager;

/** What a villager is visibly doing. The server decides; clients animate it. Walking is derived from movement. */
public enum VillagerAction {
    IDLE, WORK, CARRY, EAT, SLEEP, TALK, FIGHT, MOURN, SHOOT;

    public static VillagerAction byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : IDLE;
    }
}
