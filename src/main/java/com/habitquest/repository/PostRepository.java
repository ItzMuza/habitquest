package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Post;
import com.habitquest.model.PostType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRepository extends JpaRepository<Post, Long> {

    Page<Post> findAllByOrderByIdDesc(Pageable pageable);

    Page<Post> findByAuthorOrderByIdDesc(AppUser author, Pageable pageable);

    boolean existsByAuthorAndTypeAndRefId(AppUser author, PostType type, Long refId);
}
