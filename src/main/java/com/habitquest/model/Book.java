package com.habitquest.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A book in the shared catalog. Many users can have the same book on their shelf (see UserBook),
 * which lets quiz questions for a book be shared between players later.
 */
@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 100)
    private String author;

    @Column(length = 50)
    private String genre;

    @Column(nullable = false)
    private int totalPages;

    /** Hex color of the book cover, e.g. "#2E2680". */
    @Column(nullable = false, length = 7)
    private String coverColor = "#2E2680";
}
