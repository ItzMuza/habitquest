package com.habitquest.service;

import com.habitquest.api.BadRequestException;
import com.habitquest.api.dto.FeedDtos.*;
import com.habitquest.model.*;
import com.habitquest.repository.*;
import com.habitquest.util.LevelUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * The community feed: posts, likes ("cheers") and comments. Medals and duel wins can be shared as posts.
 * An author can delete their own posts and comments; an admin can delete any of them (moderation).
 */
@Service
@RequiredArgsConstructor
public class FeedService {

    public static final int PAGE_SIZE = 10;
    public static final int MAX_POST_LENGTH = 500;
    public static final int MAX_COMMENT_LENGTH = 300;

    private final PostRepository postRepository;
    private final PostCommentRepository commentRepository;
    private final PostLikeRepository likeRepository;
    private final UserBookRepository userBookRepository;
    private final DuelRepository duelRepository;

    // ---------- Read ----------

    /** scope = "all" (everybody) or "mine" (only my posts). */
    @Transactional(readOnly = true)
    public FeedDto list(AppUser viewer, String scope, int page) {
        PageRequest pr = PageRequest.of(Math.max(0, page), PAGE_SIZE);
        Page<Post> result = "mine".equalsIgnoreCase(scope)
                ? postRepository.findByAuthorOrderByIdDesc(viewer, pr)
                : postRepository.findAllByOrderByIdDesc(pr);
        return new FeedDto(toDtos(viewer, result.getContent()), result.getNumber(), result.hasNext());
    }

    @Transactional(readOnly = true)
    public List<CommentDto> comments(AppUser viewer, Long postId) {
        Post post = findPost(postId);
        return commentRepository.findByPostOrderByIdAsc(post).stream()
                .map(c -> toDto(viewer, c)).toList();
    }

    // ---------- Write ----------

    @Transactional
    public PostDto create(AppUser author, String text) {
        String clean = cleanText(text, MAX_POST_LENGTH);
        if (clean.isEmpty()) throw new BadRequestException("Write something to share");
        Post post = new Post();
        post.setAuthor(author);
        post.setText(clean);
        postRepository.save(post);
        return toDtos(author, List.of(post)).get(0);
    }

    /** Shares a medal or a duel win. The author must really own that medal or have won that duel. */
    @Transactional
    public PostDto share(AppUser author, ShareForm form) {
        if (form == null || form.kind() == null || form.refId() == null) {
            throw new BadRequestException("Nothing to share");
        }
        String text = cleanText(form.text(), MAX_POST_LENGTH);
        Post post = new Post();
        post.setAuthor(author);
        post.setText(text);
        post.setRefId(form.refId());

        switch (form.kind().toUpperCase()) {
            case "MEDAL" -> {
                UserBook ub = userBookRepository.findOwned(form.refId(), author)
                        .orElseThrow(() -> new IllegalArgumentException("Book not found on your shelf"));
                if (ub.getMedal() == null) {
                    throw new IllegalStateException("This book has no medal yet");
                }
                ensureNotShared(author, PostType.MEDAL, form.refId());
                post.setType(PostType.MEDAL);
                post.setAttachMedal(ub.getMedal());
                post.setAttachTitle(ub.getMedal().getLabel() + " medal");
                post.setAttachSubtitle(ub.getBook().getTitle() + " · " + ub.getBook().getAuthor());
                if (text.isEmpty()) {
                    post.setText("I broke the bottle of " + ub.getBook().getTitle() + "!");
                }
            }
            case "DUEL" -> {
                Duel d = duelRepository.findById(form.refId())
                        .orElseThrow(() -> new IllegalArgumentException("Duel not found"));
                boolean won = d.getStatus() == DuelStatus.FINISHED && d.getWinner() != null
                        && d.getWinner().getId().equals(author.getId());
                if (!won) {
                    throw new IllegalStateException("You can only share a duel you won");
                }
                ensureNotShared(author, PostType.DUEL, form.refId());
                AppUser rival = d.getChallenger().getId().equals(author.getId()) ? d.getOpponent() : d.getChallenger();
                int pot = d.getChallengerXp() + d.getOpponentXp();
                post.setType(PostType.DUEL);
                post.setAttachTitle("Duel won against " + rival.getUsername());
                post.setAttachSubtitle(pot > 0 ? "Took " + pot + " XP from the arena" : "A friendly win in the arena");
                if (text.isEmpty()) {
                    post.setText("Won a book duel against " + rival.getUsername() + "!");
                }
            }
            default -> throw new BadRequestException("You can share a medal or a duel win");
        }
        postRepository.save(post);
        return toDtos(author, List.of(post)).get(0);
    }

    /** Cheer a post, or take the cheer back when it is pressed again. */
    @Transactional
    public LikeDto toggleLike(AppUser user, Long postId) {
        Post post = findPost(postId);
        Optional<PostLike> existing = likeRepository.findByPostAndUser(post, user);
        boolean liked;
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            liked = false;
        } else {
            PostLike like = new PostLike();
            like.setPost(post);
            like.setUser(user);
            likeRepository.save(like);
            liked = true;
        }
        likeRepository.flush();
        return new LikeDto(liked, (int) likeRepository.countByPost(post));
    }

    @Transactional
    public CommentDto comment(AppUser author, Long postId, String text) {
        Post post = findPost(postId);
        String clean = cleanText(text, MAX_COMMENT_LENGTH);
        if (clean.isEmpty()) throw new BadRequestException("Write a comment first");
        PostComment c = new PostComment();
        c.setPost(post);
        c.setAuthor(author);
        c.setText(clean);
        commentRepository.save(c);
        return toDto(author, c);
    }

    @Transactional
    public void deletePost(AppUser user, Long postId) {
        Post post = findPost(postId);
        if (!canModerate(user, post.getAuthor())) {
            throw new IllegalStateException("You can delete only your own posts");
        }
        commentRepository.deleteByPost(post);
        likeRepository.deleteByPost(post);
        postRepository.delete(post);
    }

    @Transactional
    public void deleteComment(AppUser user, Long commentId) {
        PostComment c = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Comment not found"));
        if (!canModerate(user, c.getAuthor())) {
            throw new IllegalStateException("You can delete only your own comments");
        }
        commentRepository.delete(c);
    }

    // ---------- Helpers ----------

    private boolean canModerate(AppUser user, AppUser owner) {
        return user.getRole() == Role.ADMIN || user.getId().equals(owner.getId());
    }

    private Post findPost(Long id) {
        return postRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Post not found"));
    }

    private void ensureNotShared(AppUser author, PostType type, Long refId) {
        if (postRepository.existsByAuthorAndTypeAndRefId(author, type, refId)) {
            throw new IllegalStateException("You already shared this");
        }
    }

    private static String cleanText(String text, int max) {
        String t = text == null ? "" : text.trim();
        if (t.length() > max) throw new BadRequestException("Keep it under " + max + " characters");
        return t;
    }

    /** Turns posts into DTOs with three queries for the whole page (comments, likes, my likes). */
    private List<PostDto> toDtos(AppUser viewer, List<Post> posts) {
        if (posts.isEmpty()) return List.of();
        List<Long> ids = posts.stream().map(Post::getId).toList();
        Map<Long, Integer> comments = counts(commentRepository.countByPostIds(ids));
        Map<Long, Integer> likes = counts(likeRepository.countByPostIds(ids));
        Set<Long> mine = new HashSet<>(likeRepository.likedPostIds(viewer, ids));

        List<PostDto> list = new ArrayList<>();
        for (Post p : posts) {
            AttachmentDto attachment = p.getType() == PostType.TEXT ? null : new AttachmentDto(
                    p.getType().name(), p.getAttachTitle(), p.getAttachSubtitle(),
                    p.getAttachMedal() == null ? null : p.getAttachMedal().name(),
                    p.getType() == PostType.DUEL ? p.getRefId() : null);
            list.add(new PostDto(p.getId(), author(p.getAuthor()), p.getText(), attachment, p.getCreatedAt(),
                    likes.getOrDefault(p.getId(), 0), comments.getOrDefault(p.getId(), 0),
                    mine.contains(p.getId()), p.getAuthor().getId().equals(viewer.getId())));
        }
        return list;
    }

    private static Map<Long, Integer> counts(List<Object[]> rows) {
        Map<Long, Integer> map = new HashMap<>();
        for (Object[] r : rows) map.put((Long) r[0], ((Number) r[1]).intValue());
        return map;
    }

    private CommentDto toDto(AppUser viewer, PostComment c) {
        return new CommentDto(c.getId(), author(c.getAuthor()), c.getText(), c.getCreatedAt(),
                c.getAuthor().getId().equals(viewer.getId()));
    }

    public static AuthorDto author(AppUser u) {
        return new AuthorDto(u.getId(), u.getUsername(), u.getInitials(), LevelUtil.levelFor(u.getXp()));
    }
}
