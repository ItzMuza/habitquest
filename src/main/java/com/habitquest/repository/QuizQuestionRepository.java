package com.habitquest.repository;

import com.habitquest.model.QuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestion, Long> {

    List<QuizQuestion> findByBookId(Long bookId);

    long countByBookId(Long bookId);

    void deleteByBookId(Long bookId);
}
