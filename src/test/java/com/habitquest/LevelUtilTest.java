package com.habitquest;

import com.habitquest.util.LevelUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LevelUtilTest {

    @Test
    void newUserStartsAtLevelOne() {
        assertEquals(1, LevelUtil.levelFor(0));
    }

    @Test
    void levelGrowsEvery250Xp() {
        assertEquals(1, LevelUtil.levelFor(249));
        assertEquals(2, LevelUtil.levelFor(250));
        assertEquals(3, LevelUtil.levelFor(500));
    }

    @Test
    void xpIntoLevelIsTheRemainder() {
        assertEquals(50, LevelUtil.xpIntoLevel(300));
    }
}
