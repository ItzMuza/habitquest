package com.habitquest.service;

import com.habitquest.api.dto.AchievementDto;
import com.habitquest.api.dto.ProfileDto;
import com.habitquest.api.dto.ProfileDto.DayMinutesDto;
import com.habitquest.api.dto.ProfileDto.MedalDto;
import com.habitquest.model.AppUser;
import com.habitquest.model.Medal;
import com.habitquest.model.UserBook;
import com.habitquest.repository.HabitLogRepository;
import com.habitquest.repository.ReadingLogRepository;
import com.habitquest.repository.UserBookRepository;
import com.habitquest.util.LevelUtil;
import com.habitquest.util.StreakUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserService userService;
    private final HabitLogRepository habitLogRepository;
    private final ReadingLogRepository readingLogRepository;
    private final UserBookRepository userBookRepository;
    private final AchievementService achievementService;

    @Transactional(readOnly = true)
    public ProfileDto profile(String username) {
        AppUser user = userService.getByUsername(username);
        LocalDate today = LocalDate.now();

        Set<LocalDate> active = achievementService.activeDays(user, today);
        List<UserBook> withMedal = userBookRepository.findWithMedal(user);
        List<MedalDto> medals = withMedal.stream().map(ub -> new MedalDto(ub.getId(),
                ub.getBook().getTitle(), ub.getBook().getAuthor(), ub.getBook().getCoverColor(),
                ub.getMedal().name(), ub.getMedal().getLabel(), ub.getMedalAt())).toList();

        // Reading minutes for the last 7 days (oldest first) and the 7 days before
        Map<LocalDate, Integer> perDay = new HashMap<>();
        for (Object[] row : readingLogRepository.minutesPerDay(user, today.minusDays(13))) {
            perDay.put((LocalDate) row[0], ((Number) row[1]).intValue());
        }
        List<DayMinutesDto> week = new ArrayList<>();
        int weekMinutes = 0;
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            int m = perDay.getOrDefault(d, 0);
            weekMinutes += m;
            week.add(new DayMinutesDto(d.getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.ENGLISH), m, i == 0));
        }
        int previousWeek = 0;
        for (int i = 7; i <= 13; i++) previousWeek += perDay.getOrDefault(today.minusDays(i), 0);
        Integer change = previousWeek == 0 ? null : (weekMinutes - previousWeek) * 100 / previousWeek;

        List<AchievementDto> all = achievementService.listFor(user);
        List<AchievementDto> unlocked = all.stream().filter(AchievementDto::unlocked)
                .sorted(Comparator.comparing(AchievementDto::unlockedAt).reversed()).toList();
        AchievementDto next = all.stream().filter(a -> !a.unlocked())
                .max(Comparator.comparingInt(AchievementDto::percent)).orElse(null);

        int xp = user.getXp();
        int level = LevelUtil.levelFor(xp);
        int minutesToday = (int) readingLogRepository.sumMinutes(user, today);
        boolean activeToday = active.contains(today);

        return new ProfileDto(
                user.getUsername(), user.getInitials(),
                user.getCreatedAt().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                level, LevelUtil.titleFor(level), xp, LevelUtil.xpIntoLevel(xp), LevelUtil.XP_PER_LEVEL,
                activeToday ? "happy" : "sleepy",
                (int) habitLogRepository.countAll(user),
                habitLogRepository.countBetween(user, today.minusDays(6), today),
                (int) readingLogRepository.sumAllMinutes(user), minutesToday,
                StreakUtil.current(active, today), StreakUtil.longest(active),
                (int) userBookRepository.countFinished(user), LibraryService.YEARLY_GOAL,
                count(withMedal, Medal.GOLD), count(withMedal, Medal.SILVER), count(withMedal, Medal.BRONZE),
                medals,
                unlocked.size(), all.size(),
                unlocked.stream().limit(3).toList(), next,
                week, weekMinutes, change);
    }

    private int count(List<UserBook> books, Medal medal) {
        return (int) books.stream().filter(b -> b.getMedal() == medal).count();
    }
}
