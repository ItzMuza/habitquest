package com.habitquest.service;

import com.habitquest.api.dto.AchievementDto;
import com.habitquest.api.dto.ApiDtos.ToggleResult;
import com.habitquest.dto.*;
import com.habitquest.model.AppUser;
import com.habitquest.model.Habit;
import com.habitquest.model.HabitLog;
import com.habitquest.repository.HabitLogRepository;
import com.habitquest.model.ItemType;
import com.habitquest.repository.HabitRepository;
import com.habitquest.repository.MissedDayRepository;
import com.habitquest.repository.ReadingLogRepository;
import com.habitquest.util.LevelUtil;
import com.habitquest.util.StreakUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HabitService {

    private final HabitRepository habitRepository;
    private final HabitLogRepository logRepository;
    private final ReadingLogRepository readingLogRepository;
    private final UserService userService;
    private final AchievementService achievementService;
    private final MissedDayRepository missedDayRepository;
    private final ItemService itemService;

    // ---------- CRUD ----------

    @Transactional(readOnly = true)
    public List<Habit> listFor(AppUser user) {
        return habitRepository.findByUserOrderByIdAsc(user);
    }

    @Transactional(readOnly = true)
    public Habit getOwned(AppUser user, Long id) {
        return habitRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Habit not found"));
    }

    @Transactional
    public void create(AppUser user, HabitForm form) {
        Habit habit = new Habit();
        habit.setUser(user);
        // a new habit cannot be missed before it existed
        habit.setLastSettledDate(LocalDate.now().minusDays(1));
        apply(habit, form);
        habitRepository.save(habit);
    }

    @Transactional
    public void update(AppUser user, Long id, HabitForm form) {
        Habit habit = getOwned(user, id);
        apply(habit, form);
        habitRepository.save(habit);
    }

    @Transactional
    public void delete(AppUser user, Long id) {
        habitRepository.delete(getOwned(user, id));
    }

    public HabitForm toForm(Habit habit) {
        HabitForm form = new HabitForm();
        form.setName(habit.getName());
        form.setDescription(habit.getDescription());
        form.setIcon(habit.getIcon());
        if (!"ALL".equals(habit.getRepeatDays())) {
            form.setDays(new ArrayList<>(Arrays.asList(habit.getRepeatDays().split(","))));
        }
        return form;
    }

    private void apply(Habit habit, HabitForm form) {
        habit.setName(form.getName().trim());
        habit.setDescription(form.getDescription() == null ? null : form.getDescription().trim());
        habit.setIcon(form.getIcon());
        habit.setRepeatDays(form.getDays().size() == 7 ? "ALL" : String.join(",", form.getDays()));
    }

    // ---------- Completing habits ----------

    /**
     * Checks today's habit, or un-checks it if it was already done (and takes the XP back).
     * A ready Sword doubles the XP of the habit that is completed next.
     * Returns the achievements that this action unlocked (empty when un-checking).
     */
    @Transactional
    public ToggleResult toggleToday(AppUser user, Long habitId) {
        Habit habit = getOwned(user, habitId);
        LocalDate today = LocalDate.now();
        Optional<HabitLog> existing = logRepository.findByHabitAndLogDate(habit, today);

        if (existing.isPresent()) {
            HabitLog log = existing.get();
            logRepository.delete(log);
            userService.addXp(user.getId(), -log.getXpEarned());
            // the habit was done with a Sword: give the Sword back
            if (log.getXpEarned() > habit.getXpReward()) {
                itemService.grant(user, ItemType.SWORD, "Returned");
            }
            return new ToggleResult(List.of(), false, 0);
        }

        boolean sword = itemService.consumeArmedSword(user);
        int xp = habit.getXpReward() * (sword ? 2 : 1);
        HabitLog log = new HabitLog();
        log.setHabit(habit);
        log.setLogDate(today);
        log.setXpEarned(xp);
        logRepository.save(log);
        userService.addXp(user.getId(), xp);
        return new ToggleResult(achievementService.checkAndUnlock(user), sword, xp);
    }

    // ---------- Dashboard ----------

    @Transactional(readOnly = true)
    public DashboardData dashboard(String username) {
        AppUser user = userService.getByUsername(username);
        LocalDate today = LocalDate.now();

        Set<Long> doneIds = logRepository.findForUserOnDate(user, today).stream()
                .map(l -> l.getHabit().getId())
                .collect(Collectors.toSet());

        List<HabitRow> rows = habitRepository.findByUserOrderByIdAsc(user).stream()
                .filter(h -> h.isDueOn(today.getDayOfWeek()))
                .map(h -> new HabitRow(h, doneIds.contains(h.getId())))
                .toList();
        int done = (int) rows.stream().filter(HabitRow::isDone).count();

        Set<LocalDate> activeDays = new HashSet<>(logRepository.findLogDates(user, today.minusDays(365)));
        // Days with logged reading also count as "showing up"
        activeDays.addAll(readingLogRepository.findLogDates(user, today.minusDays(365)));
        // Days saved with Armor also count as "showing up"
        activeDays.addAll(missedDayRepository.findProtectedDates(user, today.minusDays(365)));

        List<DayCell> week = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            week.add(new DayCell(d.getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                    activeDays.contains(d), i == 0));
        }

        int xp = user.getXp();
        int level = LevelUtil.levelFor(xp);
        int into = LevelUtil.xpIntoLevel(xp);

        return DashboardData.builder()
                .todayLabel(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)))
                .username(user.getUsername())
                .rows(rows).doneCount(done).totalCount(rows.size()).remaining(rows.size() - done)
                .streak(StreakUtil.current(activeDays, today))
                .week(week)
                .weekCompleted(logRepository.countBetween(user, today.minusDays(6), today))
                .level(level).levelTitle(LevelUtil.titleFor(level)).xp(xp)
                .xpIntoLevel(into).xpPerLevel(LevelUtil.XP_PER_LEVEL)
                .xpToNext(LevelUtil.XP_PER_LEVEL - into)
                .progressPercent(into * 100 / LevelUtil.XP_PER_LEVEL)
                .build();
    }
}
