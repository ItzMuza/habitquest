package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Definition of an achievement. Rows are created by the seeder and can be edited by an admin later. */
@Entity
@Table(name = "achievements")
@Getter
@Setter
@NoArgsConstructor
public class Achievement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 60)
    private String title;

    @Column(nullable = false, length = 120)
    private String description;

    /** Icon key shown by the frontend, e.g. "flame", "book", "medal". */
    @Column(nullable = false, length = 20)
    private String icon = "star";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AchievementType type;

    @Column(nullable = false)
    private int threshold;

    @Column(nullable = false)
    private int rewardXp = 0;

    public Achievement(String code, String title, String description, String icon,
                       AchievementType type, int threshold, int rewardXp) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.type = type;
        this.threshold = threshold;
        this.rewardXp = rewardXp;
    }
}
