package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.QuizAttempt;
import com.habitquest.model.UserBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    Optional<QuizAttempt> findFirstByUserAndUserBookOrderByCreatedAtDesc(AppUser user, UserBook userBook);

    /** [userId, XP from quiz medals] since a moment in time (weekly leaderboard). */
    @Query("select a.user.id, sum(a.xpAwarded) from QuizAttempt a where a.createdAt >= :from group by a.user.id")
    List<Object[]> xpByUserSince(@Param("from") LocalDateTime from);
}
