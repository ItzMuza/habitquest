package com.habitquest.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Streak Duel (bonus mode): two players each take one of their habits for 7 days.
 * The player who completes the habit on more days wins {@link #REWARD_XP} XP.
 */
@Entity
@Table(name = "streak_duels")
@Getter
@Setter
@NoArgsConstructor
public class StreakDuel {

    public static final int DAYS = 7;
    public static final int REWARD_XP = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenger_id")
    private AppUser challenger;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opponent_id")
    private AppUser opponent;

    /** If the habit is deleted while the duel exists, the database sets this to null (the player forfeits the days). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challenger_habit_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Habit challengerHabit;

    /** Chosen by the opponent when the challenge is accepted. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opponent_habit_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Habit opponentHabit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StreakDuelStatus status = StreakDuelStatus.INVITED;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** First day of the 7 days (the day the challenge was accepted). */
    private LocalDate startDate;

    /** Last day of the 7 days. */
    private LocalDate endDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id")
    private AppUser winner;

    private LocalDateTime finishedAt;
}
