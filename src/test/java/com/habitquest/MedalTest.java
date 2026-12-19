package com.habitquest;

import com.habitquest.model.Medal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MedalTest {

    @Test
    void allCorrectIsGold() {
        assertEquals(Medal.GOLD, Medal.forScore(5, 5));
    }

    @Test
    void oneMissedIsSilver() {
        assertEquals(Medal.SILVER, Medal.forScore(4, 5));
    }

    @Test
    void twoMissedIsBronze() {
        assertEquals(Medal.BRONZE, Medal.forScore(3, 5));
    }

    @Test
    void threeMissedGivesNoMedal() {
        assertNull(Medal.forScore(2, 5));
        assertNull(Medal.forScore(0, 5));
    }

    @Test
    void betterMedalsGiveMoreXp() {
        assertTrue(Medal.GOLD.getXpReward() > Medal.SILVER.getXpReward());
        assertTrue(Medal.SILVER.getXpReward() > Medal.BRONZE.getXpReward());
    }
}
