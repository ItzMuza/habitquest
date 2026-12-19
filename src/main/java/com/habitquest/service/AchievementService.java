package com.habitquest.service;

import com.habitquest.api.dto.AchievementDto;
import com.habitquest.model.*;
import com.habitquest.repository.*;
import com.habitquest.util.LevelUtil;
import com.habitquest.util.StreakUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Unlocks achievements. It is called after anything that can change a counter
 * (a habit is completed, reading is logged, a quiz medal is earned).
 */
@Service
@RequiredArgsConstructor
public class AchievementService {

    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final HabitLogRepository habitLogRepository;
    private final ReadingLogRepository readingLogRepository;
    private final UserBookRepository userBookRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final MissedDayRepository missedDayRepository;

    /** Current value of every counter an achievement can track. */
    @Transactional(readOnly = true)
    public Map<AchievementType, Integer> metrics(AppUser user) {
        LocalDate today = LocalDate.now();
        Set<LocalDate> active = activeDays(user, today);
        List<UserBook> medals = userBookRepository.findWithMedal(user);
        AppUser fresh = userRepository.findById(user.getId()).orElseThrow();

        Map<AchievementType, Integer> m = new EnumMap<>(AchievementType.class);
        m.put(AchievementType.HABITS_COMPLETED, (int) habitLogRepository.countAll(user));
        m.put(AchievementType.STREAK_DAYS, StreakUtil.longest(active));
        m.put(AchievementType.BOOKS_FINISHED, (int) userBookRepository.countFinished(user));
        m.put(AchievementType.MEDALS_EARNED, medals.size());
        m.put(AchievementType.GOLD_MEDALS, (int) medals.stream().filter(b -> b.getMedal() == Medal.GOLD).count());
        m.put(AchievementType.READING_MINUTES, (int) readingLogRepository.sumAllMinutes(user));
        m.put(AchievementType.LEVEL, LevelUtil.levelFor(fresh.getXp()));
        return m;
    }

    /** Days with a completed habit or a reading session, plus days that Armor protected. */
    public Set<LocalDate> activeDays(AppUser user, LocalDate today) {
        Set<LocalDate> days = new HashSet<>(habitLogRepository.findLogDates(user, today.minusDays(365)));
        days.addAll(readingLogRepository.findLogDates(user, today.minusDays(365)));
        days.addAll(missedDayRepository.findProtectedDates(user, today.minusDays(365)));
        return days;
    }

    /** Unlocks everything the user now qualifies for and returns only the newly unlocked ones. */
    @Transactional
    public List<AchievementDto> checkAndUnlock(AppUser user) {
        Map<AchievementType, Integer> metrics = metrics(user);
        Set<Long> owned = new HashSet<>();
        userAchievementRepository.findByUserOrderByUnlockedAtDesc(user)
                .forEach(ua -> owned.add(ua.getAchievement().getId()));

        List<AchievementDto> unlocked = new ArrayList<>();
        int bonusXp = 0;
        for (Achievement a : achievementRepository.findAllByOrderByIdAsc()) {
            if (owned.contains(a.getId())) continue;
            int value = metrics.getOrDefault(a.getType(), 0);
            if (value < a.getThreshold()) continue;

            UserAchievement ua = new UserAchievement();
            ua.setUser(user);
            ua.setAchievement(a);
            userAchievementRepository.save(ua);
            bonusXp += a.getRewardXp();
            unlocked.add(AchievementDto.of(a, value, ua.getUnlockedAt()));
        }
        if (bonusXp > 0) {
            userService.addXp(user.getId(), bonusXp);
        }
        return unlocked;
    }

    /** All achievements with the user's progress, unlocked ones first. */
    @Transactional(readOnly = true)
    public List<AchievementDto> listFor(AppUser user) {
        Map<AchievementType, Integer> metrics = metrics(user);
        Map<Long, UserAchievement> owned = new HashMap<>();
        userAchievementRepository.findByUserOrderByUnlockedAtDesc(user)
                .forEach(ua -> owned.put(ua.getAchievement().getId(), ua));

        List<AchievementDto> result = new ArrayList<>();
        for (Achievement a : achievementRepository.findAllByOrderByIdAsc()) {
            UserAchievement ua = owned.get(a.getId());
            int value = metrics.getOrDefault(a.getType(), 0);
            result.add(AchievementDto.of(a, value, ua == null ? null : ua.getUnlockedAt()));
        }
        result.sort(Comparator
                .comparing((AchievementDto d) -> !d.unlocked())
                .thenComparing(d -> d.unlocked() ? 0 : -d.percent()));
        return result;
    }
}
