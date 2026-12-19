package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Habit;
import com.habitquest.model.MissedDay;
import com.habitquest.model.MissedStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MissedDayRepository extends JpaRepository<MissedDay, Long> {

    boolean existsByHabitAndMissedDate(Habit habit, LocalDate missedDate);

    @Query("select m from MissedDay m join fetch m.habit h where h.user = :user and m.status = :status "
            + "and m.missedDate >= :from order by m.missedDate desc, m.id desc")
    List<MissedDay> findForUser(@Param("user") AppUser user, @Param("status") MissedStatus status,
                                @Param("from") LocalDate from);

    @Query("select m from MissedDay m join fetch m.habit h where m.id = :id and h.user = :user")
    Optional<MissedDay> findOwned(@Param("id") Long id, @Param("user") AppUser user);

    /** Days that count for the streak because Armor protected them. */
    @Query("select m.missedDate from MissedDay m where m.habit.user = :user "
            + "and m.status = com.habitquest.model.MissedStatus.PROTECTED and m.missedDate >= :from")
    List<LocalDate> findProtectedDates(@Param("user") AppUser user, @Param("from") LocalDate from);
}
