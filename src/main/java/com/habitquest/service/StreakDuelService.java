package com.habitquest.service;

import com.habitquest.api.BadRequestException;
import com.habitquest.api.dto.DuelDtos.PlayerDto;
import com.habitquest.api.dto.StreakDuelDtos.*;
import com.habitquest.model.*;
import com.habitquest.repository.HabitLogRepository;
import com.habitquest.repository.HabitRepository;
import com.habitquest.repository.StreakDuelRepository;
import com.habitquest.repository.UserRepository;
import com.habitquest.util.LevelUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Streak Duel (bonus): each player keeps one habit for 7 days; more completed days wins 50 XP.
 * Nobody has to press a button at the end: duels are settled the next time a list or a duel is opened.
 */
@Service
@RequiredArgsConstructor
public class StreakDuelService {

    /** An invitation that nobody answers within this time is closed. */
    public static final int INVITE_HOURS = 48;

    private final StreakDuelRepository duelRepository;
    private final HabitRepository habitRepository;
    private final HabitLogRepository habitLogRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    // ---------- Lists ----------

    @Transactional
    public StreakDuelsDto overview(AppUser viewer) {
        AppUser me = reload(viewer);
        List<StreakDuel> duels = duelRepository.findAllFor(me);
        duels.forEach(this::settle);

        int played = 0, won = 0;
        List<StreakDuelDto> active = new ArrayList<>();
        List<StreakDuelDto> past = new ArrayList<>();
        for (StreakDuel d : duels) {
            if (d.getStatus() == StreakDuelStatus.FINISHED || d.getStatus() == StreakDuelStatus.DRAW) played++;
            if (d.getStatus() == StreakDuelStatus.FINISHED && d.getWinner() != null
                    && d.getWinner().getId().equals(me.getId())) won++;
            if (d.getStatus().isOpen()) active.add(toDto(me, d));
            else if (past.size() < 10) past.add(toDto(me, d));
        }
        return new StreakDuelsDto(won, played, active, past);
    }

    /** Everybody except me: a streak duel does not need equal levels. */
    @Transactional(readOnly = true)
    public List<PlayerDto> players(AppUser viewer) {
        return userRepository.findAll().stream()
                .filter(u -> !u.getId().equals(viewer.getId()))
                .sorted(Comparator.comparing(AppUser::getUsername))
                .limit(30)
                .map(StreakDuelService::player)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HabitOptionDto> habits(AppUser viewer) {
        return habitRepository.findByUserOrderByIdAsc(viewer).stream()
                .map(h -> new HabitOptionDto(h.getId(), h.getName(), h.getIcon()))
                .toList();
    }

    // ---------- Challenge and answer ----------

    @Transactional
    public StreakDuelDto challenge(AppUser viewer, StreakChallengeRequest req) {
        AppUser me = reload(viewer);
        if (req == null || req.opponentId() == null || req.habitId() == null) {
            throw new BadRequestException("Choose a rival and a habit");
        }
        AppUser rival = userRepository.findById(req.opponentId())
                .orElseThrow(() -> new IllegalArgumentException("Player not found"));
        if (rival.getId().equals(me.getId())) {
            throw new BadRequestException("You cannot challenge yourself");
        }
        Habit habit = habitRepository.findByIdAndUser(req.habitId(), me)
                .orElseThrow(() -> new IllegalArgumentException("Habit not found"));
        if (duelRepository.countBetween(me, rival, List.of(StreakDuelStatus.INVITED, StreakDuelStatus.ACTIVE)) > 0) {
            throw new IllegalStateException("You already have a streak duel with " + rival.getUsername());
        }

        StreakDuel d = new StreakDuel();
        d.setChallenger(me);
        d.setOpponent(rival);
        d.setChallengerHabit(habit);
        duelRepository.save(d);
        return toDto(me, d);
    }

    @Transactional
    public StreakDuelDto respond(AppUser viewer, Long id, StreakRespondRequest req) {
        AppUser me = reload(viewer);
        StreakDuel d = owned(me, id);
        settle(d);
        if (d.getStatus() != StreakDuelStatus.INVITED || !d.getOpponent().getId().equals(me.getId())) {
            throw new IllegalStateException("There is nothing to answer here");
        }
        if (req == null || !req.accept()) {
            d.setStatus(StreakDuelStatus.DECLINED);
            d.setFinishedAt(LocalDateTime.now());
            return toDto(me, d);
        }
        if (req.habitId() == null) {
            throw new BadRequestException("Choose the habit you will keep for 7 days");
        }
        Habit habit = habitRepository.findByIdAndUser(req.habitId(), me)
                .orElseThrow(() -> new IllegalArgumentException("Habit not found"));
        LocalDate today = LocalDate.now();
        d.setOpponentHabit(habit);
        d.setStartDate(today);
        d.setEndDate(today.plusDays(StreakDuel.DAYS - 1));
        d.setStatus(StreakDuelStatus.ACTIVE);
        return toDto(me, d);
    }

    @Transactional
    public StreakDuelDto get(AppUser viewer, Long id) {
        AppUser me = reload(viewer);
        StreakDuel d = owned(me, id);
        settle(d);
        return toDto(me, d);
    }

    // ---------- Rules ----------

    /** Closes old invitations and finishes duels whose 7 days are over. */
    private void settle(StreakDuel d) {
        LocalDate today = LocalDate.now();
        if (d.getStatus() == StreakDuelStatus.INVITED
                && ChronoUnit.HOURS.between(d.getCreatedAt(), LocalDateTime.now()) >= INVITE_HOURS) {
            d.setStatus(StreakDuelStatus.EXPIRED);
            d.setFinishedAt(LocalDateTime.now());
            return;
        }
        if (d.getStatus() != StreakDuelStatus.ACTIVE || !today.isAfter(d.getEndDate())) return;

        int a = days(d.getChallengerHabit(), d);
        int b = days(d.getOpponentHabit(), d);
        d.setFinishedAt(LocalDateTime.now());
        if (a == b) {
            d.setStatus(StreakDuelStatus.DRAW);
            return;
        }
        AppUser winner = a > b ? d.getChallenger() : d.getOpponent();
        d.setWinner(winner);
        d.setStatus(StreakDuelStatus.FINISHED);
        userService.addXp(winner.getId(), StreakDuel.REWARD_XP);
    }

    /** Days in the 7-day window on which the habit was completed. */
    private int days(Habit habit, StreakDuel d) {
        if (habit == null || d.getStartDate() == null) return 0;
        return new HashSet<>(habitLogRepository.findDates(habit, d.getStartDate(), d.getEndDate())).size();
    }

    // ---------- Helpers ----------

    private StreakDuel owned(AppUser me, Long id) {
        StreakDuel d = duelRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Duel not found"));
        boolean mine = d.getChallenger().getId().equals(me.getId()) || d.getOpponent().getId().equals(me.getId());
        if (!mine) throw new IllegalArgumentException("Duel not found");
        return d;
    }

    private AppUser reload(AppUser u) {
        return userRepository.findById(u.getId()).orElseThrow();
    }

    private static PlayerDto player(AppUser u) {
        int level = LevelUtil.levelFor(u.getXp());
        return new PlayerDto(u.getId(), u.getUsername(), u.getInitials(), level, LevelUtil.titleFor(level));
    }

    private StreakDuelDto toDto(AppUser me, StreakDuel d) {
        boolean mine = d.getChallenger().getId().equals(me.getId());
        AppUser them = mine ? d.getOpponent() : d.getChallenger();
        Habit myHabit = mine ? d.getChallengerHabit() : d.getOpponentHabit();
        Habit theirHabit = mine ? d.getOpponentHabit() : d.getChallengerHabit();
        int myDays = days(myHabit, d);
        int theirDays = days(theirHabit, d);
        int left = 0;
        if (d.getStatus() == StreakDuelStatus.ACTIVE) {
            left = (int) Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), d.getEndDate()) + 1);
        }
        boolean won = d.getStatus() == StreakDuelStatus.FINISHED && d.getWinner() != null
                && d.getWinner().getId().equals(me.getId());
        return new StreakDuelDto(d.getId(), d.getStatus().name(), d.getStatus().getLabel(), d.getStatus().isOpen(),
                mine, player(me), player(them),
                myHabit == null ? null : myHabit.getName(), theirHabit == null ? null : theirHabit.getName(),
                myDays, theirDays, StreakDuel.DAYS, d.getStartDate(), d.getEndDate(), left,
                d.getStatus() == StreakDuelStatus.INVITED && !mine, won,
                d.getWinner() == null ? null : d.getWinner().getUsername(), StreakDuel.REWARD_XP);
    }
}
