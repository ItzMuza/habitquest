package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One item in a user's inventory. When it is staked in a duel, {@link #duel} points to that duel. */
@Entity
@Table(name = "user_items")
@Getter
@Setter
@NoArgsConstructor
public class UserItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ItemType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ItemStatus status = ItemStatus.AVAILABLE;

    /** Human readable origin, e.g. "Gold medal" or "Duel win". */
    @Column(nullable = false, length = 30)
    private String source;

    /** Set only while the item is IN_BET. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "duel_id")
    private Duel duel;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
