package com.habitquest;

import com.habitquest.util.PenaltyUtil;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PenaltyUtilTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 19);

    @Test
    void neverCheckedHabitHasNothingToSettle() {
        assertEquals(TODAY, PenaltyUtil.settleFrom(null, TODAY));
    }

    @Test
    void settledYesterdayMeansNothingNew() {
        assertEquals(TODAY, PenaltyUtil.settleFrom(TODAY.minusDays(1), TODAY));
    }

    @Test
    void longBreakIsOnlyPunishedForTheLastDays() {
        assertEquals(TODAY.minusDays(PenaltyUtil.WINDOW_DAYS), PenaltyUtil.settleFrom(TODAY.minusDays(30), TODAY));
    }

    @Test
    void onlyDueAndUndoneDaysAreMissed() {
        var missed = PenaltyUtil.missedDates(d -> true, TODAY.minusDays(3), TODAY.minusDays(1), Set.of(TODAY.minusDays(2)));
        assertEquals(2, missed.size());
        assertFalse(missed.contains(TODAY.minusDays(2)));
    }

    @Test
    void habitIsOnlyMissedOnItsOwnWeekdays() {
        var missed = PenaltyUtil.missedDates(d -> d == DayOfWeek.MONDAY, TODAY.minusDays(6), TODAY.minusDays(1), Set.of());
        assertEquals(1, missed.size());
        assertEquals(DayOfWeek.MONDAY, missed.get(0).getDayOfWeek());
    }

    @Test
    void armorOnlyProtectsRecentDays() {
        assertTrue(PenaltyUtil.canProtect(TODAY.minusDays(PenaltyUtil.WINDOW_DAYS), TODAY));
        assertFalse(PenaltyUtil.canProtect(TODAY.minusDays(PenaltyUtil.WINDOW_DAYS + 1), TODAY));
    }
}
