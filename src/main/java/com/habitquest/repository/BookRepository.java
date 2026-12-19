package com.habitquest.repository;

import com.habitquest.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Optional<Book> findFirstByTitleIgnoreCaseAndAuthorIgnoreCase(String title, String author);
}
