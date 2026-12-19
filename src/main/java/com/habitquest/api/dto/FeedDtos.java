package com.habitquest.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/** All JSON shapes of the community feed and the weekly leaderboard, in one file. */
public final class FeedDtos {

    private FeedDtos() {}

    public record AuthorDto(Long id, String username, String initials, int level) {}

    /** The card under a post: a medal or a duel win. type is MEDAL or DUEL. */
    public record AttachmentDto(String type, String title, String subtitle, String medal, Long duelId) {}

    public record PostDto(Long id, AuthorDto author, String text, AttachmentDto attachment,
                          LocalDateTime createdAt, int likes, int comments, boolean liked, boolean mine) {}

    public record FeedDto(List<PostDto> posts, int page, boolean hasMore) {}

    public record PostForm(String text) {}

    /** kind = MEDAL (refId is the UserBook id) or DUEL (refId is the duel id). */
    public record ShareForm(String kind, Long refId, String text) {}

    public record CommentDto(Long id, AuthorDto author, String text, LocalDateTime createdAt, boolean mine) {}

    public record CommentForm(String text) {}

    public record LikeDto(boolean liked, int likes) {}

    public record LeaderDto(int rank, AuthorDto player, int xp, boolean me) {}

    public record LeaderboardDto(String weekLabel, List<LeaderDto> top, Integer myRank, int myXp) {}
}
