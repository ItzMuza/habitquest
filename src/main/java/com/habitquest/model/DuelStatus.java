package com.habitquest.model;

/**
 * INVITED   - the challenger sent a challenge, the opponent has not answered.
 * PICKING   - the opponent accepted; the challenger now chooses the book the opponent must answer about.
 * ACTIVE    - both books are chosen; each player answers within 24 hours.
 * FINISHED  - both played, there is a winner.   DRAW - both played, same result (bets returned).
 * DECLINED / CANCELLED - nobody played (declined, or no answer in time); bets returned.
 */
public enum DuelStatus {
    INVITED("Waiting for an answer"),
    PICKING("Choosing books"),
    ACTIVE("Live"),
    FINISHED("Finished"),
    DRAW("Draw"),
    DECLINED("Declined"),
    CANCELLED("Expired");

    private final String label;

    DuelStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** The duel is still going on and bets are locked. */
    public boolean isOpen() {
        return this == INVITED || this == PICKING || this == ACTIVE;
    }
}
