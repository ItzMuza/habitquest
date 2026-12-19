package com.habitquest.util;

/** Rules of the Duel Arena with no database inside, so they are easy to unit test. */
public final class DuelRules {

    private DuelRules() {}

    /** A player may stake at most 20% of their XP. */
    public static int maxXpBet(int xp) {
        return Math.max(0, xp) * 20 / 100;
    }

    /** Players are matched when their levels are at most this far apart. */
    public static boolean levelsClose(int levelA, int levelB, int maxGap) {
        return Math.abs(levelA - levelB) <= maxGap;
    }

    /**
     * More correct answers wins; on a tie the faster total time wins; on a second tie it is a draw.
     * Positive = A wins, negative = B wins, 0 = draw.
     */
    public static int decide(int correctA, long millisA, int correctB, long millisB) {
        if (correctA != correctB) return Integer.compare(correctA, correctB);
        if (millisA != millisB) return Long.compare(millisB, millisA);
        return 0;
    }
}
