package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * A post in the community feed. A post can carry a small "attachment" card: a medal the author earned
 * or a duel the author won. The card is a snapshot (title, subtitle) so it stays readable later.
 */
@Entity
@Table(name = "posts")
@Getter
@Setter
@NoArgsConstructor
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "author_id")
    private AppUser author;

    @Column(nullable = false, length = 500)
    private String text = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PostType type = PostType.TEXT;

    /** UserBook id (type MEDAL) or Duel id (type DUEL). Used to stop the same win being shared twice. */
    private Long refId;

    @Column(length = 150)
    private String attachTitle;

    @Column(length = 200)
    private String attachSubtitle;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Medal attachMedal;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
