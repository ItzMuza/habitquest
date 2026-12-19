package com.habitquest.util;

import java.time.LocalDate;
import java.util.Set;

/** Streak rules in one place, shared by the dashboard, the profile and achievements. */
public final class StreakUtil {

    private StreakUtil() {}

    /** Days in a row with some activity. Today does not break the streak until the day is over. */
    public static int current(Set<LocalDate> activeDays, LocalDate today) {
        LocalDate cursor = activeDays.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (activeDays.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    /** Longest run of consecutive active days ever. */
    public static int longest(Set<LocalDate> activeDays) {
        int best = 0;
        for (LocalDate d : activeDays) {
            if (activeDays.contains(d.minusDays(1))) continue; // not the start of a run
            int len = 0;
            LocalDate c = d;
            while (activeDays.contains(c)) {
                len++;
                c = c.plusDays(1);
            }
            best = Math.max(best, len);
        }
        return best;
    }
}
