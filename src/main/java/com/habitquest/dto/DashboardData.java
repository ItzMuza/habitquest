package com.habitquest.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class DashboardData {
    private String todayLabel;
    private String username;

    private List<HabitRow> rows;
    private int doneCount;
    private int totalCount;
    private int remaining;

    private int streak;
    private List<DayCell> week;
    private long weekCompleted;

    private int level;
    private String levelTitle;
    private int xp;
    private int xpIntoLevel;
    private int xpPerLevel;
    private int xpToNext;
    private int progressPercent;
}
