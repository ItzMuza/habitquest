package com.habitquest;

import com.habitquest.util.StreakUtil;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StreakUtilTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 10);

    @Test
    void noActivityMeansNoStreak() {
        assertEquals(0, StreakUtil.current(Set.of(), TODAY));
        assertEquals(0, StreakUtil.longest(Set.of()));
    }

    @Test
    void todayCountsWhenActive() {
        Set<LocalDate> days = Set.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2));
        assertEquals(3, StreakUtil.current(days, TODAY));
    }

    @Test
    void todayDoesNotBreakTheStreakUntilTheDayIsOver() {
        Set<LocalDate> days = Set.of(TODAY.minusDays(1), TODAY.minusDays(2));
        assertEquals(2, StreakUtil.current(days, TODAY));
    }

    @Test
    void aMissedDayBreaksTheStreak() {
        Set<LocalDate> days = Set.of(TODAY, TODAY.minusDays(2), TODAY.minusDays(3));
        assertEquals(1, StreakUtil.current(days, TODAY));
    }

    @Test
    void longestFindsTheBestRun() {
        Set<LocalDate> days = Set.of(
                TODAY, TODAY.minusDays(1),
                TODAY.minusDays(10), TODAY.minusDays(11), TODAY.minusDays(12), TODAY.minusDays(13));
        assertEquals(4, StreakUtil.longest(days));
    }
}
