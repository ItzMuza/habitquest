package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "habits")
@Getter
@Setter
@NoArgsConstructor
public class Habit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(length = 120)
    private String description;

    /** Icon key, e.g. "book", "moon". The template turns it into an SVG icon. */
    @Column(nullable = false, length = 20)
    private String icon = "star";

    /** "ALL" or a comma separated list of DayOfWeek names, e.g. "MONDAY,WEDNESDAY". */
    @Column(nullable = false)
    private String repeatDays = "ALL";

    @Column(nullable = false)
    private int xpReward = 20;

    @OneToMany(mappedBy = "habit", cascade = CascadeType.REMOVE)
    private List<HabitLog> logs = new ArrayList<>();

    @OneToMany(mappedBy = "habit", cascade = CascadeType.REMOVE)
    private List<MissedDay> missedDays = new ArrayList<>();

    /** Last day that was already checked for a missed habit. Null for habits created before penalties existed. */
    private LocalDate lastSettledDate;

    public boolean isDueOn(DayOfWeek day) {
        return "ALL".equals(repeatDays) || Arrays.asList(repeatDays.split(",")).contains(day.name());
    }
}
