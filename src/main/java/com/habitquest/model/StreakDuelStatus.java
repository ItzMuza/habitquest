package com.habitquest.model;

/** Life of a Streak Duel: INVITED -> ACTIVE (7 days) -> FINISHED or DRAW. A rival can also decline, or not answer. */
public enum StreakDuelStatus {
    INVITED("Waiting for an answer"),
    ACTIVE("Live"),
    FINISHED("Finished"),
    DRAW("Draw"),
    DECLINED("Declined"),
    EXPIRED("Expired");

    private final String label;

    StreakDuelStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    public boolean isOpen() { return this == INVITED || this == ACTIVE; }
}
