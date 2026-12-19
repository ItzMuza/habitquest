package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** One player's quiz inside a duel: the questions they got, and how well and how fast they answered. */
@Entity
@Table(name = "duel_rounds",
       uniqueConstraints = @UniqueConstraint(columnNames = {"duel_id", "player_id"}))
@Getter
@Setter
@NoArgsConstructor
public class DuelRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "duel_id")
    private Duel duel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id")
    private AppUser player;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "duel_round_questions", joinColumns = @JoinColumn(name = "round_id"))
    @OrderColumn(name = "position")
    @Column(name = "question_id", nullable = false)
    private List<Long> questionIds = new ArrayList<>();

    @Column(nullable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private int correctCount = 0;

    @Column(nullable = false)
    private long totalMillis = 0;

    public boolean isSubmitted() { return submittedAt != null; }
}
