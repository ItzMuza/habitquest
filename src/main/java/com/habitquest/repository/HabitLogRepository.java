package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Habit;
import com.habitquest.model.HabitLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HabitLogRepository extends JpaRepository<HabitLog, Long> {

    Optional<HabitLog> findByHabitAndLogDate(Habit habit, LocalDate logDate);

    @Query("select l from HabitLog l where l.habit.user = :user and l.logDate = :date")
    List<HabitLog> findForUserOnDate(@Param("user") AppUser user, @Param("date") LocalDate date);

    @Query("select distinct l.logDate from HabitLog l where l.habit.user = :user and l.logDate >= :from")
    List<LocalDate> findLogDates(@Param("user") AppUser user, @Param("from") LocalDate from);

    @Query("select count(l) from HabitLog l where l.habit.user = :user and l.logDate between :from and :to")
    long countBetween(@Param("user") AppUser user, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select l.logDate from HabitLog l where l.habit = :habit and l.logDate between :from and :to")
    List<LocalDate> findDates(@Param("habit") Habit habit, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select count(l) from HabitLog l where l.habit.user = :user")
    long countAll(@Param("user") AppUser user);

    /** [userId, XP earned from habits] for everybody in a date range (weekly leaderboard). */
    @Query("select l.habit.user.id, sum(l.xpEarned) from HabitLog l where l.logDate between :from and :to group by l.habit.user.id")
    List<Object[]> xpByUserBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
