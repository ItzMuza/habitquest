package com.habitquest.model;

/** Medal for a finished book, depending on how many quiz answers were correct. */
public enum Medal {
    GOLD("Gold", 100),
    SILVER("Silver", 60),
    BRONZE("Bronze", 30);

    private final String label;
    private final int xpReward;

    Medal(String label, int xpReward) {
        this.label = label;
        this.xpReward = xpReward;
    }

    public String getLabel() { return label; }

    public int getXpReward() { return xpReward; }

    /** 5/5 = gold, 4/5 = silver, 3/5 = bronze, fewer = no medal (null). */
    public static Medal forScore(int correct, int total) {
        if (total <= 0) return null;
        int missed = total - correct;
        if (missed == 0) return GOLD;
        if (missed == 1) return SILVER;
        if (missed == 2) return BRONZE;
        return null;
    }
}
