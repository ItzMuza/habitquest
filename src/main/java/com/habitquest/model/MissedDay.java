package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** One row = "this habit was due on this day and was not completed". */
@Entity
@Table(name = "missed_days",
       uniqueConstraints = @UniqueConstraint(columnNames = {"habit_id", "missedDate"}))
@Getter
@Setter
@NoArgsConstructor
public class MissedDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habit_id")
    private Habit habit;

    @Column(nullable = false)
    private LocalDate missedDate;

    @Column(nullable = false)
    private int xpPenalty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MissedStatus status = MissedStatus.PENALIZED;
}
