package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Post;
import com.habitquest.model.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    Optional<PostLike> findByPostAndUser(Post post, AppUser user);

    long countByPost(Post post);

    void deleteByPost(Post post);

    @Query("select l.post.id, count(l) from PostLike l where l.post.id in :ids group by l.post.id")
    List<Object[]> countByPostIds(@Param("ids") Collection<Long> ids);

    @Query("select l.post.id from PostLike l where l.user = :user and l.post.id in :ids")
    List<Long> likedPostIds(@Param("user") AppUser user, @Param("ids") Collection<Long> ids);
}
