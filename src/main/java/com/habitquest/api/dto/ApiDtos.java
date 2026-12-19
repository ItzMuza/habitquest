package com.habitquest.api.dto;

import com.habitquest.api.dto.ItemDtos.ItemsSummaryDto;
import com.habitquest.api.dto.ItemDtos.MissedDto;
import com.habitquest.dto.DashboardData;
import com.habitquest.dto.DayCell;
import com.habitquest.dto.LibraryView;
import com.habitquest.dto.ReadingSummary;
import com.habitquest.model.AppUser;
import com.habitquest.model.Habit;
import com.habitquest.model.UserBook;
import com.habitquest.util.LevelUtil;

import java.time.LocalDate;
import java.util.List;

/** JSON shapes of the REST API (dashboard, library, user). The quiz and profile have their own files. */
public final class ApiDtos {

    private ApiDtos() {}

    // ---------- User ----------

    public record UserDto(Long id, String username, String email, String initials, String role,
                          int level, String levelTitle, int xp, int xpIntoLevel, int xpPerLevel) {
        public static UserDto of(AppUser u) {
            int level = LevelUtil.levelFor(u.getXp());
            return new UserDto(u.getId(), u.getUsername(), u.getEmail(), u.getInitials(), u.getRole().name(),
                    level, LevelUtil.titleFor(level), u.getXp(),
                    LevelUtil.xpIntoLevel(u.getXp()), LevelUtil.XP_PER_LEVEL);
        }
    }

    // ---------- Books ----------

    public record BookCardDto(Long id, String title, String author, String genre, int totalPages,
                              String coverColor, String status, String statusLabel, int currentPage,
                              int progressPercent, LocalDate startedAt, LocalDate finishedAt, int xpAwarded,
                              String medal, String medalLabel, LocalDate medalAt, boolean quizAvailable) {
        public static BookCardDto of(UserBook ub) {
            var b = ub.getBook();
            return new BookCardDto(ub.getId(), b.getTitle(), b.getAuthor(), b.getGenre(), b.getTotalPages(),
                    b.getCoverColor(), ub.getStatus().name(), ub.getStatus().getLabel(), ub.getCurrentPage(),
                    ub.getProgressPercent(), ub.getStartedAt(), ub.getFinishedAt(), ub.getXpAwarded(),
                    ub.getMedal() == null ? null : ub.getMedal().name(),
                    ub.getMedal() == null ? null : ub.getMedal().getLabel(),
                    ub.getMedalAt(), ub.isQuizAvailable());
        }
    }

    public record ReadingDto(BookCardDto currentBook, int minutesToday, int goal, int bottlePercent, int minutesLeft) {
        public static ReadingDto of(ReadingSummary s) {
            return new ReadingDto(s.getCurrentBook() == null ? null : BookCardDto.of(s.getCurrentBook()),
                    s.getMinutesToday(), s.getGoal(), s.getBottlePercent(), s.getMinutesLeft());
        }
    }

    public record LibraryDto(ReadingDto summary, int countAll, int countReading, int countWanted, int countFinished,
                             List<BookCardDto> cards, int page, int totalPages, int totalItems, int from, int to,
                             int year, int yearFinished, int yearGoal, int yearPercent) {
        public static LibraryDto of(LibraryView v) {
            return new LibraryDto(ReadingDto.of(v.getSummary()), v.getCountAll(), v.getCountReading(),
                    v.getCountWanted(), v.getCountFinished(),
                    v.getCards().stream().map(BookCardDto::of).toList(),
                    v.getPage(), v.getTotalPages(), v.getTotalItems(), v.getFrom(), v.getTo(),
                    v.getYear(), v.getYearFinished(), v.getYearGoal(), v.getYearPercent());
        }
    }

    public record LogReadingResult(String message, List<AchievementDto> newAchievements) {}

    // ---------- Habits / dashboard ----------

    public record HabitDto(Long id, String name, String description, String icon, int xpReward, boolean done) {}

    public record DayDto(String label, boolean done, boolean today) {
        public static DayDto of(DayCell c) {
            return new DayDto(c.getLabel(), c.isDone(), c.isToday());
        }
    }

    public record DashboardDto(String todayLabel, String username, List<HabitDto> habits,
                               int doneCount, int totalCount, int remaining, int streak,
                               List<DayDto> week, long weekCompleted,
                               int level, String levelTitle, int xp, int xpIntoLevel, int xpPerLevel,
                               int xpToNext, int progressPercent, ReadingDto reading,
                               ItemsSummaryDto items, List<MissedDto> missed) {
        public static DashboardDto of(DashboardData d, ReadingSummary reading,
                                      ItemsSummaryDto items, List<MissedDto> missed) {
            List<HabitDto> habits = d.getRows().stream().map(r -> {
                Habit h = r.getHabit();
                return new HabitDto(h.getId(), h.getName(), h.getDescription(), h.getIcon(),
                        h.getXpReward(), r.isDone());
            }).toList();
            return new DashboardDto(d.getTodayLabel(), d.getUsername(), habits, d.getDoneCount(),
                    d.getTotalCount(), d.getRemaining(), d.getStreak(),
                    d.getWeek().stream().map(DayDto::of).toList(), d.getWeekCompleted(),
                    d.getLevel(), d.getLevelTitle(), d.getXp(), d.getXpIntoLevel(), d.getXpPerLevel(),
                    d.getXpToNext(), d.getProgressPercent(), ReadingDto.of(reading), items, missed);
        }
    }

    /** swordUsed = a ready Sword doubled the XP of this habit; xpEarned = XP for it. */
    public record ToggleResult(List<AchievementDto> newAchievements, boolean swordUsed, int xpEarned) {}
}
