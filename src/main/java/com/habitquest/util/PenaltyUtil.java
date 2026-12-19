package com.habitquest.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Rules for "a habit was missed", with no database inside so they are easy to unit test. */
public final class PenaltyUtil {

    /** XP taken for one missed habit. */
    public static final int PENALTY_XP = 10;
    /** How many past days are checked (and can still be protected with Armor). Longer breaks are not punished further. */
    public static final int WINDOW_DAYS = 3;

    private PenaltyUtil() {}

    /**
     * First day that still has to be checked. Today is never checked: the day is not over yet.
     * A habit that was never checked has nothing to settle (the caller marks yesterday as settled).
     */
    public static LocalDate settleFrom(LocalDate lastSettled, LocalDate today) {
        if (lastSettled == null) return today;
        LocalDate from = lastSettled.plusDays(1);
        LocalDate earliest = today.minusDays(WINDOW_DAYS);
        return from.isBefore(earliest) ? earliest : from;
    }

    /** Days between from and to (inclusive) on which the habit was due and was not completed. */
    public static List<LocalDate> missedDates(Predicate<DayOfWeek> dueOn, LocalDate from, LocalDate to,
                                              Set<LocalDate> doneDates) {
        List<LocalDate> missed = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (dueOn.test(d.getDayOfWeek()) && !doneDates.contains(d)) {
                missed.add(d);
            }
        }
        return missed;
    }

    /** Armor can only protect a recent missed day. */
    public static boolean canProtect(LocalDate missedDate, LocalDate today) {
        return !missedDate.isBefore(today.minusDays(WINDOW_DAYS));
    }
}
