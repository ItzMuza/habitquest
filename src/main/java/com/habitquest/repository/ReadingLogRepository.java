package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.ReadingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ReadingLogRepository extends JpaRepository<ReadingLog, Long> {

    @Query("select coalesce(sum(r.minutes), 0) from ReadingLog r where r.user = :user and r.logDate = :date")
    long sumMinutes(@Param("user") AppUser user, @Param("date") LocalDate date);

    @Query("select distinct r.logDate from ReadingLog r where r.user = :user and r.logDate >= :from")
    List<LocalDate> findLogDates(@Param("user") AppUser user, @Param("from") LocalDate from);

    @Query("select coalesce(sum(r.minutes), 0) from ReadingLog r where r.user = :user")
    long sumAllMinutes(@Param("user") AppUser user);

    @Query("select coalesce(sum(r.minutes), 0) from ReadingLog r where r.user = :user and r.logDate between :from and :to")
    long sumMinutesBetween(@Param("user") AppUser user, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select r.logDate, sum(r.minutes) from ReadingLog r where r.user = :user and r.logDate >= :from group by r.logDate")
    List<Object[]> minutesPerDay(@Param("user") AppUser user, @Param("from") LocalDate from);
}
