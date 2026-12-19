package com.habitquest.service;

import com.habitquest.api.dto.ItemDtos.MissedDto;
import com.habitquest.model.*;
import com.habitquest.repository.HabitLogRepository;
import com.habitquest.repository.HabitRepository;
import com.habitquest.repository.MissedDayRepository;
import com.habitquest.util.PenaltyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The cost of missing a habit, and Armor.
 * A day is checked once it is over: if a habit was due and not completed, the user loses {@link PenaltyUtil#PENALTY_XP} XP
 * (the level can drop). Armor gives the XP back and the day counts for the streak.
 */
@Service
@RequiredArgsConstructor
public class PenaltyService {

    private final HabitRepository habitRepository;
    private final HabitLogRepository logRepository;
    private final MissedDayRepository missedDayRepository;
    private final UserService userService;
    private final ItemService itemService;

    /** Checks the days that passed since the last visit. Safe to call on every dashboard load. */
    @Transactional
    public void settle(AppUser user) {
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        for (Habit habit : habitRepository.findByUserOrderByIdAsc(user)) {
            LocalDate from = PenaltyUtil.settleFrom(habit.getLastSettledDate(), today);
            if (!from.isAfter(yesterday)) {
                Set<LocalDate> done = new HashSet<>(logRepository.findDates(habit, from, yesterday));
                for (LocalDate day : PenaltyUtil.missedDates(habit::isDueOn, from, yesterday, done)) {
                    if (missedDayRepository.existsByHabitAndMissedDate(habit, day)) continue;
                    MissedDay missed = new MissedDay();
                    missed.setHabit(habit);
                    missed.setMissedDate(day);
                    missed.setXpPenalty(PenaltyUtil.PENALTY_XP);
                    missedDayRepository.save(missed);
                    userService.addXp(user.getId(), -PenaltyUtil.PENALTY_XP);
                }
            }
            if (habit.getLastSettledDate() == null || habit.getLastSettledDate().isBefore(yesterday)) {
                habit.setLastSettledDate(yesterday);
                habitRepository.save(habit);
            }
        }
    }

    /** Missed days that Armor can still protect. */
    @Transactional(readOnly = true)
    public List<MissedDto> protectable(AppUser user) {
        LocalDate from = LocalDate.now().minusDays(PenaltyUtil.WINDOW_DAYS);
        return missedDayRepository.findForUser(user, MissedStatus.PENALIZED, from).stream()
                .map(m -> new MissedDto(m.getId(), m.getHabit().getId(), m.getHabit().getName(), m.getHabit().getIcon(),
                        m.getMissedDate(), m.getXpPenalty()))
                .toList();
    }

    /** "Use Armor" on a missed habit: the XP comes back and the day counts for the streak. One Armor covers one missed habit. */
    @Transactional
    public void useArmor(AppUser user, Long missedDayId) {
        MissedDay missed = missedDayRepository.findOwned(missedDayId, user)
                .orElseThrow(() -> new IllegalArgumentException("Missed habit not found"));
        if (missed.getStatus() == MissedStatus.PROTECTED) {
            throw new IllegalStateException("This day is already protected");
        }
        if (!PenaltyUtil.canProtect(missed.getMissedDate(), LocalDate.now())) {
            throw new IllegalStateException("Armor can only protect the last " + PenaltyUtil.WINDOW_DAYS + " days");
        }
        itemService.consumeArmor(user);
        missed.setStatus(MissedStatus.PROTECTED);
        missedDayRepository.save(missed);
        userService.addXp(user.getId(), missed.getXpPenalty());
    }
}
