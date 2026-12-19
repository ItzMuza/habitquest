package com.habitquest.api.dto;

import com.habitquest.api.dto.DuelDtos.PlayerDto;

import java.time.LocalDate;
import java.util.List;

/** JSON shapes of the Streak Duel (bonus mode). */
public final class StreakDuelDtos {

    private StreakDuelDtos() {}

    public record HabitOptionDto(Long id, String name, String icon) {}

    public record StreakDuelDto(
            Long id, String status, String statusLabel, boolean open, boolean iAmChallenger,
            PlayerDto me, PlayerDto them, String myHabit, String theirHabit,
            int myDays, int theirDays, int totalDays, LocalDate startDate, LocalDate endDate, int daysLeft,
            boolean canRespond, boolean iWon, String winnerName, int rewardXp) {}

    public record StreakDuelsDto(int won, int played, List<StreakDuelDto> active, List<StreakDuelDto> past) {}

    public record StreakChallengeRequest(Long opponentId, Long habitId) {}

    /** accept=false declines. When accepting, habitId is the habit you will keep for 7 days. */
    public record StreakRespondRequest(boolean accept, Long habitId) {}
}
