package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Habit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {

    List<Habit> findByUserOrderByIdAsc(AppUser user);

    Optional<Habit> findByIdAndUser(Long id, AppUser user);
}
