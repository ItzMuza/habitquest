package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** A book on one user's shelf, with that user's reading progress. */
@Entity
@Table(name = "user_books",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "book_id"}))
@Getter
@Setter
@NoArgsConstructor
public class UserBook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReadingStatus status = ReadingStatus.WANT_TO_READ;

    @Column(nullable = false)
    private int currentPage = 0;

    private LocalDate startedAt;

    private LocalDate finishedAt;

    @Column(nullable = false)
    private int xpAwarded = 0;

    /** Best medal from the quiz, or null while the book has no medal yet. */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Medal medal;

    private LocalDate medalAt;

    public int getProgressPercent() {
        if (status == ReadingStatus.FINISHED) return 100;
        int total = book.getTotalPages();
        return total == 0 ? 0 : Math.min(100, currentPage * 100 / total);
    }

    public boolean isReading() { return status == ReadingStatus.READING; }
    public boolean isWanted() { return status == ReadingStatus.WANT_TO_READ; }
    public boolean isFinished() { return status == ReadingStatus.FINISHED; }

    /** Finished and no medal yet: the quiz can be taken. */
    public boolean isQuizAvailable() { return isFinished() && medal == null; }
}
