package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A book duel between two players. Decks hold ids of UserBook rows (finished books with a medal).
 * The opponent chooses which book of the challenger's deck the challenger must answer about, and vice versa.
 */
@Entity
@Table(name = "duels")
@Getter
@Setter
@NoArgsConstructor
public class Duel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenger_id")
    private AppUser challenger;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opponent_id")
    private AppUser opponent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private DuelStatus status = DuelStatus.INVITED;

    /** XP staked by each side. It is taken from the player when the bet is locked. */
    @Column(nullable = false)
    private int challengerXp = 0;

    @Column(nullable = false)
    private int opponentXp = 0;

    /** Staked item types, e.g. "ARMOR,SWORD". Kept as history even after the items change owner. */
    @Column(nullable = false)
    private String challengerItems = "";

    @Column(nullable = false)
    private String opponentItems = "";

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "duel_challenger_deck", joinColumns = @JoinColumn(name = "duel_id"))
    @OrderColumn(name = "position")
    @Column(name = "user_book_id", nullable = false)
    private List<Long> challengerDeck = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "duel_opponent_deck", joinColumns = @JoinColumn(name = "duel_id"))
    @OrderColumn(name = "position")
    @Column(name = "user_book_id", nullable = false)
    private List<Long> opponentDeck = new ArrayList<>();

    /** UserBook id (from the challenger's deck) that the challenger must answer about. Chosen by the opponent. */
    private Long bookForChallenger;

    /** UserBook id (from the opponent's deck) that the opponent must answer about. Chosen by the challenger. */
    private Long bookForOpponent;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** When the current step has to be done. After that the duel is cancelled and the bets are returned. */
    @Column(nullable = false)
    private LocalDateTime deadline;

    private LocalDateTime finishedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id")
    private AppUser winner;

    /** Item type the winner received as a random drop, or null. */
    @Column(length = 10)
    private String droppedItem;
}
