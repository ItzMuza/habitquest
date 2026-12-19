package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** One reading session: "I read for N minutes and reached page P". */
@Entity
@Table(name = "reading_logs")
@Getter
@Setter
@NoArgsConstructor
public class ReadingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_book_id")
    private UserBook userBook;

    @Column(nullable = false)
    private LocalDate logDate;

    @Column(nullable = false)
    private int minutes;

    @Column(nullable = false)
    private int pagesRead;
}
