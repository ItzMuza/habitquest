package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.QuizAttempt;
import com.habitquest.model.UserBook;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    Optional<QuizAttempt> findFirstByUserAndUserBookOrderByCreatedAtDesc(AppUser user, UserBook userBook);
}
