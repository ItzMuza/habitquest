package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One try at the quiz of a finished book. The medal is null when too few answers were correct. */
@Entity
@Table(name = "quiz_attempts")
@Getter
@Setter
@NoArgsConstructor
public class QuizAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_book_id")
    private UserBook userBook;

    @Column(nullable = false)
    private int correctCount;

    @Column(nullable = false)
    private int totalQuestions;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Medal medal;

    @Column(nullable = false)
    private int xpAwarded = 0;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
