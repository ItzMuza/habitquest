package com.habitquest.api.dto;

import com.habitquest.model.Achievement;

import java.time.LocalDateTime;

public record AchievementDto(String code, String title, String description, String icon,
                             int threshold, int progress, int percent, int rewardXp,
                             boolean unlocked, LocalDateTime unlockedAt) {

    public static AchievementDto of(Achievement a, int value, LocalDateTime unlockedAt) {
        int shown = Math.min(value, a.getThreshold());
        int percent = a.getThreshold() == 0 ? 100 : shown * 100 / a.getThreshold();
        return new AchievementDto(a.getCode(), a.getTitle(), a.getDescription(), a.getIcon(),
                a.getThreshold(), shown, percent, a.getRewardXp(), unlockedAt != null, unlockedAt);
    }
}
