package com.habitquest.repository;

import com.habitquest.model.Post;
import com.habitquest.model.PostComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {

    List<PostComment> findByPostOrderByIdAsc(Post post);

    void deleteByPost(Post post);

    /** [postId, number of comments] for a page of posts, so the feed does not run one query per post. */
    @Query("select c.post.id, count(c) from PostComment c where c.post.id in :ids group by c.post.id")
    List<Object[]> countByPostIds(@Param("ids") Collection<Long> ids);

    long countByPost(Post post);
}
