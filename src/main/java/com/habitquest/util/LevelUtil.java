package com.habitquest.util;

/** XP and level rules in one place. Every level needs the same amount of XP (easy to explain and test). */
public final class LevelUtil {

    public static final int XP_PER_LEVEL = 250;

    private LevelUtil() {}

    public static int levelFor(int xp) {
        return xp / XP_PER_LEVEL + 1;
    }

    public static int xpIntoLevel(int xp) {
        return xp % XP_PER_LEVEL;
    }

    public static String titleFor(int level) {
        if (level < 5) return "Sprout";
        if (level < 10) return "Wanderer";
        if (level < 20) return "Explorer";
        return "Legend";
    }
}
