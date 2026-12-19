package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Drop chance (0 to 100 percent) for one source. Stored in the database so an admin can balance it. */
@Entity
@Table(name = "drop_rules")
@Getter
@Setter
@NoArgsConstructor
public class DropRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private DropSource source;

    @Column(nullable = false)
    private int chancePercent;

    public DropRule(DropSource source, int chancePercent) {
        this.source = source;
        this.chancePercent = chancePercent;
    }
}
