package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Book;
import com.habitquest.model.UserBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserBookRepository extends JpaRepository<UserBook, Long> {

    @Query("select ub from UserBook ub join fetch ub.book where ub.user = :user order by ub.id desc")
    List<UserBook> findAllWithBook(@Param("user") AppUser user);

    @Query("select ub from UserBook ub join fetch ub.book where ub.id = :id and ub.user = :user")
    Optional<UserBook> findOwned(@Param("id") Long id, @Param("user") AppUser user);

    boolean existsByUserAndBook(AppUser user, Book book);

    @Query("select count(ub) from UserBook ub where ub.user = :user and ub.status = com.habitquest.model.ReadingStatus.FINISHED")
    long countFinished(@Param("user") AppUser user);

    @Query("select ub from UserBook ub join fetch ub.book where ub.user = :user and ub.medal is not null order by ub.medalAt desc, ub.id desc")
    List<UserBook> findWithMedal(@Param("user") AppUser user);

    boolean existsByBook(Book book);
}
