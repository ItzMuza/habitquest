package com.habitquest;

import com.habitquest.util.DuelRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DuelRulesTest {

    @Test
    void xpBetIsAtMostTwentyPercent() {
        assertEquals(100, DuelRules.maxXpBet(500));
        assertEquals(0, DuelRules.maxXpBet(4));
        assertEquals(0, DuelRules.maxXpBet(-10));
    }

    @Test
    void levelsMustBeWithinThree() {
        assertTrue(DuelRules.levelsClose(5, 8, 3));
        assertFalse(DuelRules.levelsClose(5, 9, 3));
    }

    @Test
    void moreCorrectAnswersWins() {
        assertTrue(DuelRules.decide(4, 90_000, 3, 10_000) > 0);
        assertTrue(DuelRules.decide(2, 10_000, 3, 90_000) < 0);
    }

    @Test
    void tieIsDecidedByTime() {
        assertTrue(DuelRules.decide(3, 40_000, 3, 50_000) > 0);
        assertTrue(DuelRules.decide(3, 60_000, 3, 50_000) < 0);
    }

    @Test
    void sameAnswersAndTimeIsADraw() {
        assertEquals(0, DuelRules.decide(3, 50_000, 3, 50_000));
    }
}
