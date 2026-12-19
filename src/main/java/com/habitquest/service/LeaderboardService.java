package com.habitquest.service;

import com.habitquest.api.dto.FeedDtos.AuthorDto;
import com.habitquest.api.dto.FeedDtos.LeaderDto;
import com.habitquest.api.dto.FeedDtos.LeaderboardDto;
import com.habitquest.model.AppUser;
import com.habitquest.repository.HabitLogRepository;
import com.habitquest.repository.QuizAttemptRepository;
import com.habitquest.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * Weekly leaderboard (bonus feature): XP earned from Monday to Sunday of this week.
 * It counts XP from completed habits and from quiz medals, so the ranking starts again every week.
 */
@Service
@RequiredArgsConstructor
public class LeaderboardService {

    public static final int TOP = 5;

    private final HabitLogRepository habitLogRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public LeaderboardDto weekly(AppUser viewer) {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);

        Map<Long, Integer> xp = new HashMap<>();
        for (Object[] r : habitLogRepository.xpByUserBetween(monday, sunday)) {
            xp.merge((Long) r[0], ((Number) r[1]).intValue(), Integer::sum);
        }
        for (Object[] r : quizAttemptRepository.xpByUserSince(monday.atStartOfDay())) {
            xp.merge((Long) r[0], ((Number) r[1]).intValue(), Integer::sum);
        }
        xp.values().removeIf(v -> v <= 0);

        List<Map.Entry<Long, Integer>> sorted = new ArrayList<>(xp.entrySet());
        sorted.sort((a, b) -> {
            int byXp = Integer.compare(b.getValue(), a.getValue());
            return byXp != 0 ? byXp : Long.compare(a.getKey(), b.getKey());
        });

        Map<Long, AppUser> users = new HashMap<>();
        userRepository.findAllById(sorted.stream().limit(TOP).map(Map.Entry::getKey).toList())
                .forEach(u -> users.put(u.getId(), u));

        List<LeaderDto> top = new ArrayList<>();
        Integer myRank = null;
        for (int i = 0; i < sorted.size(); i++) {
            Map.Entry<Long, Integer> e = sorted.get(i);
            if (e.getKey().equals(viewer.getId())) myRank = i + 1;
            if (i < TOP) {
                AppUser u = users.get(e.getKey());
                if (u == null) continue;
                AuthorDto player = FeedService.author(u);
                top.add(new LeaderDto(i + 1, player, e.getValue(), u.getId().equals(viewer.getId())));
            }
        }
        DateTimeFormatter f = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
        return new LeaderboardDto(monday.format(f) + " – " + sunday.format(f), top, myRank,
                xp.getOrDefault(viewer.getId(), 0));
    }
}
