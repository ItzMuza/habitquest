package com.habitquest.api.dto;

import java.time.LocalDate;
import java.util.List;

public record ProfileDto(
        String username, String initials, String memberSince,
        int level, String levelTitle, int xp, int xpIntoLevel, int xpPerLevel, String mood,
        int habitsCompleted, long habitsThisWeek,
        int readingMinutes, int minutesToday,
        int streak, int bestStreak,
        int booksFinished, int yearlyGoal,
        int goldMedals, int silverMedals, int bronzeMedals,
        List<MedalDto> medals,
        int achievementsUnlocked, int achievementsTotal,
        List<AchievementDto> recentAchievements, AchievementDto nextAchievement,
        List<DayMinutesDto> week, int weekMinutes, Integer weekChangePercent) {

    public record MedalDto(Long userBookId, String title, String author, String coverColor,
                           String medal, String medalLabel, LocalDate earnedAt) {}

    public record DayMinutesDto(String label, int minutes, boolean today) {}
}
